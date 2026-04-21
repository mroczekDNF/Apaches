--//AS: dlaczego istnieje katalog app/bin? wydaje się byc w całości niepotrzebny

-- Drop tables in correct order (respecting foreign key constraints)
DROP TABLE IF EXISTS lockers CASCADE;
DROP TABLE IF EXISTS packages CASCADE;
DROP TABLE IF EXISTS orders CASCADE;
DROP TABLE IF EXISTS working_days CASCADE;
DROP TABLE IF EXISTS apaches CASCADE;

-- Drop and recreate types
DROP TYPE IF EXISTS order_status CASCADE;
DROP TYPE IF EXISTS weekday CASCADE;

CREATE TYPE weekday AS ENUM (
  'MONDAY',
  'TUESDAY',
  'WEDNESDAY',
  'THURSDAY',
  'FRIDAY',
  'SATURDAY',
  'SUNDAY'
);

CREATE TYPE order_status AS ENUM (
  'to_be_delivered',
  'to_be_picked_up',
  'to_be_returned',
  'picked_up',
  'returned'
);

-- Create tables
CREATE TABLE apaches (
  id varchar(6) PRIMARY KEY,
  location varchar NOT NULL,
  is_accessible bool NOT NULL,
  is_round_the_clock bool NOT NULL
);

CREATE TABLE working_days (
  apache_id varchar(6) NOT NULL,
  weekday weekday NOT NULL,
  opening_time timetz NOT NULL,
  closing_time timetz NOT NULL,
  PRIMARY KEY (apache_id, weekday),
  FOREIGN KEY (apache_id) REFERENCES apaches (id)
);

CREATE TABLE orders (
  id varchar PRIMARY KEY,
  status order_status NOT NULL,
  pickup_deadline timetz
);

CREATE TABLE packages (
  id varchar PRIMARY KEY,
  order_id varchar NOT NULL,
  FOREIGN KEY (order_id) REFERENCES orders (id)
);

CREATE TABLE lockers (
  apache_id varchar(6) NOT NULL,
  index int NOT NULL,
  width float NOT NULL,
  height float NOT NULL,
  depth float NOT NULL,
  is_accessible bool NOT NULL,
  package_id varchar,
  PRIMARY KEY (apache_id, index),
  FOREIGN KEY (apache_id) REFERENCES apaches (id),
  FOREIGN KEY (package_id) REFERENCES packages (id)
);