-- Initial schema captured from the Task 2.5 MySQL 8.0.44 baseline.

CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `email` varchar(100) NOT NULL,
  `mental_state` enum('MILD_DISTRESS','MODERATE_DISTRESS','NORMAL','OK','SEVERE_DISTRESS','STRESS') NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `role` enum('ADMIN','DOCTOR','USER') NOT NULL,
  `status` enum('ACTIVE','PENDING','REJECTED','SUSPENDED') NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `username` varchar(50) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK6dotkott2kjsp8vw4d0m25fb7` (`email`),
  UNIQUE KEY `UKr43af9ap4edm43mmtq01oddj6` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `hospitals` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `address` varchar(255) NOT NULL,
  `contact_number` varchar(255) DEFAULT NULL,
  `name` varchar(255) NOT NULL,
  `website` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `doctor_profiles` (
  `id` bigint NOT NULL,
  `badge_tier` enum('EXPERT','GRANDMASTER','INTERMEDIATE','MASTER','NOVICE') NOT NULL,
  `communities_created` int DEFAULT NULL,
  `engagement_score` int DEFAULT NULL,
  `license_no` varchar(40) NOT NULL,
  `patients_helped` int DEFAULT NULL,
  `posts_created` int DEFAULT NULL,
  `specialty` varchar(60) NOT NULL,
  `total_points` int DEFAULT NULL,
  `xp_points` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `FK4j5amkl4ngyprhjvyf1md39h9` FOREIGN KEY (`id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `doctor_badge_history` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `awarded_at` datetime(6) NOT NULL,
  `badge_tier` enum('EXPERT','GRANDMASTER','INTERMEDIATE','MASTER','NOVICE') NOT NULL,
  `doctor_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK8e6m9pcpknugixg1cgl4t4vmd` (`doctor_id`),
  CONSTRAINT `FK8e6m9pcpknugixg1cgl4t4vmd` FOREIGN KEY (`doctor_id`) REFERENCES `doctor_profiles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `doctor_hospitals` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `doctor_id` bigint NOT NULL,
  `hospital_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKl79xv2khj4kn3lm6jxu4a17r2` (`doctor_id`),
  KEY `FK7oguewukcdperkpxday7gp1rg` (`hospital_id`),
  CONSTRAINT `FK7oguewukcdperkpxday7gp1rg` FOREIGN KEY (`hospital_id`) REFERENCES `hospitals` (`id`),
  CONSTRAINT `FKl79xv2khj4kn3lm6jxu4a17r2` FOREIGN KEY (`doctor_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `availability_slots` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `end_time` datetime(6) NOT NULL,
  `is_available` bit(1) DEFAULT NULL,
  `start_time` datetime(6) NOT NULL,
  `doctor_id` bigint NOT NULL,
  `hospital_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK5v4ab9hx2i24g3q6bw7q1494f` (`doctor_id`),
  KEY `FK7ev3djr5lgn16n0b3d6b3fr5o` (`hospital_id`),
  CONSTRAINT `FK5v4ab9hx2i24g3q6bw7q1494f` FOREIGN KEY (`doctor_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FK7ev3djr5lgn16n0b3d6b3fr5o` FOREIGN KEY (`hospital_id`) REFERENCES `hospitals` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `appointments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `notes` varchar(255) DEFAULT NULL,
  `reason` varchar(255) DEFAULT NULL,
  `scheduled_at` datetime(6) NOT NULL,
  `status` enum('CANCELLED','COMPLETED','CONFIRMED','NO_SHOW','PENDING') NOT NULL,
  `availability_slot_id` bigint DEFAULT NULL,
  `doctor_id` bigint NOT NULL,
  `hospital_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKjtuv6hrsekwuctju547kxo7qn` (`availability_slot_id`),
  KEY `FK6u6s6egu60m2cbdjno44jbipa` (`doctor_id`),
  KEY `FKeeih4i61q7xq9esuqp1xi6flp` (`hospital_id`),
  KEY `FK886ced1atxgvnf1o3oxtj5m4s` (`user_id`),
  CONSTRAINT `FK4x650d6lnshwnctkbn1b2tjb8` FOREIGN KEY (`availability_slot_id`) REFERENCES `availability_slots` (`id`),
  CONSTRAINT `FK6u6s6egu60m2cbdjno44jbipa` FOREIGN KEY (`doctor_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FK886ced1atxgvnf1o3oxtj5m4s` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKeeih4i61q7xq9esuqp1xi6flp` FOREIGN KEY (`hospital_id`) REFERENCES `hospitals` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `communities` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `description` varchar(500) DEFAULT NULL,
  `name` varchar(80) NOT NULL,
  `topic_tag` varchar(50) DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `created_by` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK3vr2q12p5v4unsi7025edy28c` (`name`),
  KEY `FKhu58kqkbabws9cbbptc6n6534` (`created_by`),
  CONSTRAINT `FKhu58kqkbabws9cbbptc6n6534` FOREIGN KEY (`created_by`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `community_members` (
  `joined_at` datetime(6) DEFAULT NULL,
  `role` enum('MEMBER','MODERATOR','OWNER') NOT NULL,
  `community_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`community_id`,`user_id`),
  KEY `FKme7k1stbnwi6cpmm8a6sgcikn` (`user_id`),
  CONSTRAINT `FKme7k1stbnwi6cpmm8a6sgcikn` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKqn9g17tqcwnoy41o2am9fnlep` FOREIGN KEY (`community_id`) REFERENCES `communities` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `posts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `anonymous` bit(1) NOT NULL,
  `body` tinytext NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `image_url` varchar(255) DEFAULT NULL,
  `is_deleted` bit(1) DEFAULT NULL,
  `title` varchar(120) NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `author_id` bigint NOT NULL,
  `community_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK6xvn0811tkyo3nfjk2xvqx6ns` (`author_id`),
  KEY `FK7rk45ficmsfhe8n1dojvqt6ui` (`community_id`),
  CONSTRAINT `FK6xvn0811tkyo3nfjk2xvqx6ns` FOREIGN KEY (`author_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FK7rk45ficmsfhe8n1dojvqt6ui` FOREIGN KEY (`community_id`) REFERENCES `communities` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `blog` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `anonymous` bit(1) DEFAULT NULL,
  `content` tinytext NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `title` varchar(200) NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `author_id` bigint DEFAULT NULL,
  `community_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FK4v4ymc0irlkpq9aowljw4mdrs` (`author_id`),
  KEY `FKd0ytpfrq4oe62mwki98fidt65` (`community_id`),
  CONSTRAINT `FK4v4ymc0irlkpq9aowljw4mdrs` FOREIGN KEY (`author_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKd0ytpfrq4oe62mwki98fidt65` FOREIGN KEY (`community_id`) REFERENCES `communities` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `comments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `body` tinytext NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `is_deleted` bit(1) DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `author_id` bigint NOT NULL,
  `parent_comment_id` bigint DEFAULT NULL,
  `post_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKn2na60ukhs76ibtpt9burkm27` (`author_id`),
  KEY `FK7h839m3lkvhbyv3bcdv7sm4fj` (`parent_comment_id`),
  KEY `FKh4c7lvsc298whoyd4w9ta25cr` (`post_id`),
  CONSTRAINT `FK7h839m3lkvhbyv3bcdv7sm4fj` FOREIGN KEY (`parent_comment_id`) REFERENCES `comments` (`id`),
  CONSTRAINT `FKh4c7lvsc298whoyd4w9ta25cr` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`),
  CONSTRAINT `FKn2na60ukhs76ibtpt9burkm27` FOREIGN KEY (`author_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `reactions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `type` enum('ANGRY','HAHA','LIKE','LOVE','SAD','SUPPORT','THANKFUL','WOW') NOT NULL,
  `comment_id` bigint DEFAULT NULL,
  `post_id` bigint DEFAULT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKaeq6cssia730m2nihyav05ui1` (`post_id`,`user_id`),
  UNIQUE KEY `UKqosob8hv8ipngatdxg9i3gcrq` (`comment_id`,`user_id`),
  KEY `FKqmewaibcp5bxtlqxc2cawhuln` (`user_id`),
  CONSTRAINT `FK49rifnmyo1sd243acaysemlbw` FOREIGN KEY (`comment_id`) REFERENCES `comments` (`id`),
  CONSTRAINT `FKh8b4h9wybhu8tc5w11e8t3krc` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`),
  CONSTRAINT `FKqmewaibcp5bxtlqxc2cawhuln` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `chat_messages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `community_id` bigint DEFAULT NULL,
  `message` varchar(1000) NOT NULL,
  `room_id` varchar(255) NOT NULL,
  `timestamp` datetime(6) NOT NULL,
  `user_id` bigint NOT NULL,
  `username` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `meetings` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) DEFAULT NULL,
  `description` varchar(1000) NOT NULL,
  `end_time` datetime(6) NOT NULL,
  `is_active` bit(1) DEFAULT NULL,
  `meeting_id` varchar(255) NOT NULL,
  `start_time` datetime(6) NOT NULL,
  `title` varchar(255) NOT NULL,
  `community_id` bigint NOT NULL,
  `host_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKa7ehnae832y3tgroc9dgxooe8` (`community_id`),
  KEY `FKsa773v03wufueg9de8cmjydr4` (`host_id`),
  CONSTRAINT `FKa7ehnae832y3tgroc9dgxooe8` FOREIGN KEY (`community_id`) REFERENCES `communities` (`id`),
  CONSTRAINT `FKsa773v03wufueg9de8cmjydr4` FOREIGN KEY (`host_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `meeting_attendees` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `joined_at` datetime(6) DEFAULT NULL,
  `left_at` datetime(6) DEFAULT NULL,
  `meeting_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKjrrh506w4qj7m1kap6fup86ni` (`meeting_id`),
  KEY `FK2ok8604933c4xrov05cgtwh0t` (`user_id`),
  CONSTRAINT `FK2ok8604933c4xrov05cgtwh0t` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKjrrh506w4qj7m1kap6fup86ni` FOREIGN KEY (`meeting_id`) REFERENCES `meetings` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `quiz_results` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `score` int NOT NULL,
  `submitted_at` datetime(6) DEFAULT NULL,
  `user_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKc31xkn83q9v6yf9gh2spkvxrc` (`user_id`),
  CONSTRAINT `FKc31xkn83q9v6yf9gh2spkvxrc` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `nlp_results` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `analyzed_text` varchar(5000) NOT NULL,
  `confidence_score` double NOT NULL,
  `content_type` enum('BLOG','POST') NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `prediction` varchar(255) NOT NULL,
  `source_id` bigint NOT NULL,
  `community_id` bigint DEFAULT NULL,
  `user_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKr3t7pogpr6ec3rpfilb5no5q8` (`community_id`),
  KEY `FK9cgkp37i3yp4skc934y8s05rh` (`user_id`),
  CONSTRAINT `FK9cgkp37i3yp4skc934y8s05rh` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKr3t7pogpr6ec3rpfilb5no5q8` FOREIGN KEY (`community_id`) REFERENCES `communities` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
