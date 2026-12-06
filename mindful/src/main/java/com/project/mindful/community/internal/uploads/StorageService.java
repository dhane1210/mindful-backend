package com.project.mindful.community.internal.uploads;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.channels.Channels;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributeView;
import java.util.Set;
import java.util.UUID;

@Service
public class StorageService {
    public static final String PRIVATE_PREFIX = "/uploads/community/";
    private static final String PRIVATE_NAME = "[0-9a-f-]{36}\\.(jpg|png)";
    private final Path root;
    private final int inputLimit;
    private final int outputLimit;
    private final int dimensionLimit;
    private final long pixelLimit;

    public StorageService(@Value("${mindful.upload.root:uploads}") String root,
                          @Value("${mindful.upload.input-bytes:5242880}") int inputLimit,
                          @Value("${mindful.upload.output-bytes:5242880}") int outputLimit,
                          @Value("${mindful.upload.max-dimension:4096}") int dimensionLimit,
                          @Value("${mindful.upload.max-pixels:12000000}") long pixelLimit) throws IOException {
        this.root = Path.of(root).toAbsolutePath().normalize();
        if (inputLimit <= 0 || outputLimit <= 0 || dimensionLimit <= 0 || pixelLimit <= 0) {
            throw new IllegalArgumentException("Invalid image limits");
        }
        this.inputLimit = inputLimit;
        this.outputLimit = outputLimit;
        this.dimensionLimit = dimensionLimit;
        this.pixelLimit = pixelLimit;
        Files.createDirectories(this.root);
        try (var directory = openDirectory(this.root)) {
            Path privateDirectory = this.root.resolve("community");
            if (!Files.exists(privateDirectory, LinkOption.NOFOLLOW_LINKS)) {
                try {
                    Files.createDirectory(privateDirectory);
                } catch (FileAlreadyExistsException ignored) {
                    // Another application instance initialized the same directory.
                }
            }
            try (var verified = directory.newDirectoryStream(Path.of("community"), LinkOption.NOFOLLOW_LINKS)) {
                // Verify the private directory without following links.
            }
        }
    }

    public String store(MultipartFile file) {
        if (file.getSize() > inputLimit) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        }
        Image image;
        try (var input = file.getInputStream()) {
            image = normalize(input, inputLimit);
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
        String name = UUID.randomUUID() + "." + image.extension();
        Path leaf = Path.of(name);
        try (var directory = openDirectory(root.resolve("community"))) {
            try (var output = Channels.newOutputStream(directory.newByteChannel(leaf,
                    Set.of(StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)))) {
                try {
                    output.write(image.bytes());
                } catch (IOException ex) {
                    directory.deleteFile(leaf);
                    throw ex;
                }
            }
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
        return PRIVATE_PREFIX + name;
    }

    public Image read(String name, boolean managed) {
        if (!validName(name, managed)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        Path leaf = Path.of(name);
        try (var directory = openDirectory(managed ? root.resolve("community") : root)) {
            if (!directory.getFileAttributeView(leaf, BasicFileAttributeView.class, LinkOption.NOFOLLOW_LINKS)
                    .readAttributes().isRegularFile()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            try (var input = Channels.newInputStream(directory.newByteChannel(leaf,
                    Set.of(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)))) {
                return normalize(input, managed ? outputLimit : inputLimit);
            }
        } catch (IOException | ResponseStatusException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    public boolean isManaged(String url) {
        return url != null && url.startsWith(PRIVATE_PREFIX)
                && validName(url.substring(PRIVATE_PREFIX.length()), true);
    }

    public void removeManaged(String url) {
        if (!isManaged(url)) {
            return;
        }
        try (var directory = openDirectory(root.resolve("community"))) {
            directory.deleteFile(Path.of(url.substring(PRIVATE_PREFIX.length())));
        } catch (NoSuchFileException ignored) {
            // Already removed.
        } catch (IOException ex) {
            org.slf4j.LoggerFactory.getLogger(StorageService.class).warn("Managed image cleanup failed");
        }
    }

    private boolean validName(String name, boolean managed) {
        return managed ? name.matches(PRIVATE_NAME)
                : name.matches("[a-zA-Z0-9][a-zA-Z0-9 ._()-]{0,230}") && !name.contains("..");
    }

    private Image normalize(InputStream input, int limit) throws IOException {
        byte[] bytes = input.readNBytes(Math.addExact(limit, 1));
        if (bytes.length > limit) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        }
        try (var stream = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) {
                throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
            }
            var reader = readers.next();
            try {
                String format = reader.getFormatName();
                boolean jpeg = "JPEG".equalsIgnoreCase(format);
                if (!jpeg && !"PNG".equalsIgnoreCase(format)) {
                    throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
                }
                reader.setInput(stream, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > dimensionLimit || height > dimensionLimit
                        || (long) width * height > pixelLimit) {
                    throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
                }
                BufferedImage source = reader.read(0);
                BufferedImage clean = new BufferedImage(width, height,
                        jpeg ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB);
                var graphics = clean.createGraphics();
                try {
                    graphics.drawImage(source, 0, 0, null);
                } finally {
                    graphics.dispose();
                }
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                try (var encoded = new MemoryCacheImageOutputStream(output) {
                    @Override
                    public void write(int value) throws IOException {
                        requireOutputCapacity(1);
                        super.write(value);
                    }

                    @Override
                    public void write(byte[] data, int offset, int length) throws IOException {
                        requireOutputCapacity(length);
                        super.write(data, offset, length);
                    }

                    private void requireOutputCapacity(int length) throws IOException {
                        if (getStreamPosition() > (long) outputLimit - length) {
                            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
                        }
                    }
                }) {
                    if (!ImageIO.write(clean, jpeg ? "jpeg" : "png", encoded)) {
                        throw new IOException("Image encoding unavailable");
                    }
                    if (encoded.length() > outputLimit) {
                        throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
                    }
                }
                if (output.size() > outputLimit) {
                    throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
                }
                return new Image(output.toByteArray(), jpeg ? "jpg" : "png");
            } finally {
                reader.dispose();
            }
        }
    }

    private SecureDirectoryStream<Path> openDirectory(Path path) throws IOException {
        var initial = Files.newDirectoryStream(path.getRoot());
        if (!(initial instanceof SecureDirectoryStream<Path> directory)) {
            initial.close();
            throw new IOException("Secure directory operations unavailable");
        }
        for (Path component : path) {
            try (var parent = directory) {
                directory = parent.newDirectoryStream(component, LinkOption.NOFOLLOW_LINKS);
            }
        }
        return directory;
    }

    public record Image(byte[] bytes, String extension) {
        public String mediaType() {
            return extension.equals("jpg") ? "image/jpeg" : "image/png";
        }
    }
}
