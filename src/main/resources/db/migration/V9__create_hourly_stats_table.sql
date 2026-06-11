-- Create table to store hourly statistics of requests
CREATE TABLE hourly_request_statistics (
    id SERIAL PRIMARY KEY,
    snapshot_timestamp TIMESTAMPTZ NOT NULL UNIQUE,
    successful_requests BIGINT NOT NULL DEFAULT 0,
    failed_requests BIGINT NOT NULL DEFAULT 0,
    total_requests BIGINT GENERATED ALWAYS AS (successful_requests + failed_requests) STORED,
    success_rate NUMERIC(5, 2) GENERATED ALWAYS AS (
        CASE 
            WHEN (successful_requests + failed_requests) = 0 THEN 0.00
            ELSE ROUND((successful_requests::NUMERIC / (successful_requests + failed_requests)) * 100, 2)
        END
    ) STORED,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Create index for efficient time-range queries
CREATE INDEX idx_hourly_req_stats_timestamp ON hourly_request_statistics (snapshot_timestamp DESC);