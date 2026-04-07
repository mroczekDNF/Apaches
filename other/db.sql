CREATE TYPE "weekday" AS ENUM (
  'Monday',
  'Tuesday',
  'Wednesday',
  'Thursday',
  'Friday',
  'Saturday',
  'Sunday'
);

CREATE TYPE "order_status" AS ENUM (
  'to_be_delivered',
  'to_be_picked_up',
  'to_be_returned',
  'picked_up',
  'returned'
);

CREATE TABLE "apaches" (
  "id" varchar(6) PRIMARY KEY,
  "location_id" int NOT NULL,
  "is_accessible" bool NOT NULL,
  "is_round_the_clock" bool NOT NULL
);

CREATE TABLE "locations" (
  "id" int PRIMARY KEY,
  "country" varchar NOT NULL,
  "city" varchar NOT NULL,
  "street" varchar NOT NULL,
  "building" varchar NOT NULL
);

CREATE TABLE "working_days" (
  "apache_id" varchar(6) NOT NULL,
  "weekday" weekday NOT NULL,
  "opening_time" timetz NOT NULL,
  "closing_time" timetz NOT NULL,
  PRIMARY KEY ("apache_id", "weekday")
);

CREATE TABLE "lockers" (
  "apache_id" varchar(6) NOT NULL,
  "index" int NOT NULL,
  "width" float NOT NULL,
  "height" float NOT NULL,
  "depth" float NOT NULL,
  "is_accessible" bool NOT NULL,
  "package_id" varchar,
  PRIMARY KEY ("apache_id", "index")
);

CREATE TABLE "orders" (
  "id" varchar PRIMARY KEY,
  "status" order_status NOT NULL,
  "pickup_deadline" timetz
);

CREATE TABLE "packages" (
  "id" varchar PRIMARY KEY,
  "order_id" varchar NOT NULL
);

ALTER TABLE "apaches" ADD FOREIGN KEY ("location_id") REFERENCES "locations" ("id") DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "working_days" ADD FOREIGN KEY ("apache_id") REFERENCES "apaches" ("id") DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "lockers" ADD FOREIGN KEY ("apache_id") REFERENCES "apaches" ("id") DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "lockers" ADD FOREIGN KEY ("package_id") REFERENCES "packages" ("id") DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "packages" ADD FOREIGN KEY ("order_id") REFERENCES "orders" ("id") DEFERRABLE INITIALLY IMMEDIATE;
