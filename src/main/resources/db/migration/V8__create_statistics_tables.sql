-- Create table to store daily statistics snapshots
CREATE TABLE
    daily_statistics (
        id SERIAL PRIMARY KEY,
        snapshot_date DATE NOT NULL UNIQUE,
        total_orders bigint NOT NULL,
        completed_orders bigint NOT NULL,
        completion_rate numeric(5, 2) NOT NULL,
        available_lockers bigint NOT NULL,
        total_lockers bigint NOT NULL,
        locker_availability numeric(5, 2) NOT NULL,
        total_packages bigint NOT NULL,
        pending_packages bigint NOT NULL,
        returned_packages bigint NOT NULL,
        created_at timestamptz NOT NULL DEFAULT NOW()
    );

-- Create index for efficient date-based queries
CREATE INDEX idx_daily_statistics_date ON daily_statistics (snapshot_date DESC);
