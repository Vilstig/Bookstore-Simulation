CREATE TABLE authors (
    id         VARCHAR(36)  PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    surname    VARCHAR(255) NOT NULL,
    deleted_at TIMESTAMP
);

CREATE TABLE books (
    id         VARCHAR(36)  PRIMARY KEY,
    title      VARCHAR(255) NOT NULL,
    author_id  VARCHAR(36)  REFERENCES authors(id),
    pages      INT          NOT NULL DEFAULT 0,
    deleted_at TIMESTAMP
);

CREATE TABLE readers (
    id         VARCHAR(36)  PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    surname    VARCHAR(255) NOT NULL,
    deleted_at TIMESTAMP
);

CREATE TABLE rentals (
    id          VARCHAR(36) PRIMARY KEY,
    book_id     VARCHAR(36) NOT NULL REFERENCES books(id),
    reader_id   VARCHAR(36) NOT NULL REFERENCES readers(id),
    rental_date DATE,
    return_date DATE
);

CREATE TABLE users (
    id          VARCHAR(36)  PRIMARY KEY,
    google_id   VARCHAR(255) UNIQUE,
    email       VARCHAR(255) UNIQUE,
    name        VARCHAR(255),
    picture_url TEXT,
    role        VARCHAR(50)  NOT NULL,
    created_at  TIMESTAMP
);
