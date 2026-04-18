--//AS: dlaczego istnieje katalog app/bin? wydaje się byc w całości niepotrzebny

DROP TYPE IF EXISTS "weekday" CASCADE;
CREATE TYPE "weekday" AS ENUM (
  'Monday',
  'Tuesday',
  'Wednesday',
  'Thursday',
  'Friday',
  'Saturday',
  'Sunday'
);

DROP TYPE IF EXISTS "order_status" CASCADE;
CREATE TYPE "order_status" AS ENUM (
  'to_be_delivered',
  'to_be_picked_up',
  'to_be_returned',
  'picked_up',
  'returned'
);

CREATE TABLE IF NOT EXISTS "apaches" (
  "id" varchar(6) PRIMARY KEY,
  "location" varchar NOT NULL,
  "is_accessible" bool NOT NULL,
  "is_round_the_clock" bool NOT NULL
);

CREATE TABLE IF NOT EXISTS "working_days" (
  "apache_id" varchar(6) NOT NULL,
  "weekday" weekday NOT NULL,
  "opening_time" timetz NOT NULL,
  "closing_time" timetz NOT NULL,
  PRIMARY KEY ("apache_id", "weekday"),
  FOREIGN KEY ("apache_id") REFERENCES "apaches" ("id")
);

CREATE TABLE IF NOT EXISTS "orders" (
  "id" varchar PRIMARY KEY,
  "status" order_status NOT NULL,
  "pickup_deadline" timetz
);

CREATE TABLE IF NOT EXISTS "packages" (
  "id" varchar PRIMARY KEY,
  "order_id" varchar NOT NULL,
  FOREIGN KEY ("order_id") REFERENCES "orders" ("id")
);

CREATE TABLE IF NOT EXISTS "lockers" (
  "apache_id" varchar(6) NOT NULL,
  "index" int NOT NULL,
  "width" float NOT NULL,
  "height" float NOT NULL,
  "depth" float NOT NULL,
  "is_accessible" bool NOT NULL,
  "package_id" varchar,
  PRIMARY KEY ("apache_id", "index"),
  FOREIGN KEY ("apache_id") REFERENCES "apaches" ("id"),
  FOREIGN KEY ("package_id") REFERENCES "packages" ("id")
);