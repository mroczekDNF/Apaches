-- Drop tables in correct order (respecting foreign key constraints)
DROP TABLE IF EXISTS lockers CASCADE;

DROP TABLE IF EXISTS packages CASCADE;

DROP TABLE IF EXISTS orders CASCADE;

DROP TABLE IF EXISTS working_days CASCADE;

DROP TABLE IF EXISTS apaches CASCADE;

-- Create tables
CREATE TABLE
    apaches (
        id varchar(6) PRIMARY KEY,
        location varchar NOT NULL,
        accessibility varchar NOT NULL CHECK (accessibility IN ('NONE', 'BOTTOM', 'TOP')),
        working_hours_model varchar NOT NULL CHECK (
            working_hours_model IN ('ROUND_THE_CLOCK', 'WORKING_DAYS')
        )
    );

CREATE TABLE
    working_days (
        apache_id varchar(6) NOT NULL,
        weekday varchar NOT NULL CHECK (
            weekday IN (
                'MONDAY',
                'TUESDAY',
                'WEDNESDAY',
                'THURSDAY',
                'FRIDAY',
                'SATURDAY',
                'SUNDAY'
            )
        ),
        opening_time time NOT NULL,
        closing_time time NOT NULL,
        PRIMARY KEY (apache_id, weekday),
        FOREIGN KEY (apache_id) REFERENCES apaches (id)
    );

CREATE TABLE
    orders (
        id varchar PRIMARY KEY,
        status varchar NOT NULL CHECK (
            status IN (
                'TO_BE_DELIVERED',
                'TO_BE_PICKED_UP',
                'TO_BE_RETURNED',
                'PICKED_UP',
                'RETURNED'
            )
        ),
        pickup_deadline timestamptz
    );

CREATE TABLE
    packages (
        id varchar PRIMARY KEY,
        order_id varchar NOT NULL,
        FOREIGN KEY (order_id) REFERENCES orders (id)
    );

CREATE TABLE
    lockers (
        apache_id varchar(6) NOT NULL,
        indx int NOT NULL, -- not index because it is a keyword and might cause conflicts
        width_mm int NOT NULL,
        height_mm int NOT NULL,
        depth_mm int NOT NULL,
        accessibility varchar NOT NULL CHECK (accessibility IN ('NONE', 'BOTTOM', 'TOP')),
        package_id varchar,
        PRIMARY KEY (apache_id, indx),
        FOREIGN KEY (apache_id) REFERENCES apaches (id),
        FOREIGN KEY (package_id) REFERENCES packages (id)
    );