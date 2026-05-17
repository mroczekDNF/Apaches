-- Create table for Apache issue reports
CREATE TABLE
    apache_issues (
        id varchar PRIMARY KEY,
        apache_id varchar(6) NOT NULL,
        description text NOT NULL,
        reported_at timestamptz NOT NULL,
        FOREIGN KEY (apache_id) REFERENCES apaches (id)
    );

CREATE INDEX idx_apache_issues_apache_id ON apache_issues (apache_id);

CREATE INDEX idx_apache_issues_reported_at ON apache_issues (reported_at);