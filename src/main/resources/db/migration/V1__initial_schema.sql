CREATE TABLE customization (
    object_name    VARCHAR(128) NOT NULL,
    attribute_name VARCHAR(128) NOT NULL,
    column_name    VARCHAR(128) NOT NULL,
    display_label  VARCHAR(256) NOT NULL,
    data_type      VARCHAR(32)  NOT NULL,
    mandatory      BOOLEAN      NOT NULL,
    CONSTRAINT pk_customization PRIMARY KEY (object_name, attribute_name),
    CONSTRAINT uq_customization_column UNIQUE (object_name, column_name)
);
