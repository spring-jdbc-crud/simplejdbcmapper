CREATE SCHEMA IF NOT EXISTS schema1;

CREATE TABLE schema1.orders (
	id bigint NOT NULL AUTO_INCREMENT,
	order_date timestamp NULL,
	customer_id integer NULL,
	status varchar(100) NULL,
	created_on timestamp NULL,
	created_by varchar(100) NULL,
	updated_on timestamp NULL,
	updated_by varchar(100) NULL,
	version integer NULL,
	last_mapped_col varchar(100),
	CONSTRAINT order_pk PRIMARY KEY (id)
);

CREATE TABLE schema1.order_line (
	order_line_id integer NOT NULL AUTO_INCREMENT,
	order_id bigint NOT NULL,
	product_id integer,
	num_of_units integer,
	last_mapped_col varchar(100),
	CONSTRAINT order_line_pk PRIMARY KEY (order_line_id)
);

CREATE TABLE schema1.customer (
	id integer NOT NULL AUTO_INCREMENT,
	first_name varchar(100),
	last_name varchar(100) NOT NULL,
	CONSTRAINT customer_pk PRIMARY KEY (id)
);

CREATE TABLE schema1.product (
	id integer NOT NULL,
	name varchar(100) NOT NULL,
	cost numeric(10,3) NULL,
	description varchar(100) NULL,
	created_on timestamp NULL,
	created_by varchar(100) NULL,
	updated_on timestamp NULL,
	updated_by varchar(100) NULL,
	version integer NULL,
	last_mapped_col varchar(100),
	CONSTRAINT product_pk PRIMARY KEY (id)
);


CREATE TABLE schema1.person (
	person_id varchar(100) NOT NULL,
	first_name varchar(100) NOT NULL,
	last_name varchar(100) NOT NULL,
	created_on timestamp NULL,
	created_by varchar(100) NULL,
	updated_on timestamp NULL,
	updated_by varchar(100) NULL,
	version integer NULL,
	CONSTRAINT person_pk PRIMARY KEY (person_id)
);

CREATE VIEW schema1.person_view AS
SELECT person_id, first_name, last_name
FROM schema1.person;

CREATE TABLE schema1.type_check (
   id integer NOT NULL AUTO_INCREMENT,
   local_date_data date,
   java_util_date_data date,
   local_date_time_data timestamp,
   java_util_date_ts_data timestamp,
   big_decimal_data numeric(10,2),
   boolean_val BOOLEAN,
   image blob,
   text_data text,
   offset_date_time_data timestamp,
   byte_data tinyint,
   string_enum varchar(100),
   CONSTRAINT type_check_pk PRIMARY KEY (id)
);

CREATE TABLE schema1.annotation_check (
   id integer NOT NULL,  
   id2 integer,
   something varchar(100),
   created_on1 timestamp,
   created_on2 timestamp,
   created_by1 varchar(100),
   created_by2 varchar(100),
   updated_on1 timestamp,
   updated_on2 timestamp,
   updated_by1 varchar(100),
   updated_by2 varchar(100),
   version1 integer,
   version2 integer
);

CREATE TABLE schema1.no_id_object (
   something varchar(100)
);


CREATE TABLE schema1.employee (
	id integer NOT NULL AUTO_INCREMENT,
	first_name varchar(100) NOT NULL,
	last_name varchar(100) NOT NULL,
	CONSTRAINT employee_pk PRIMARY KEY (id)
);

CREATE TABLE schema1.skill (
	id integer NOT NULL AUTO_INCREMENT,
	name varchar(100) NOT NULL,
	CONSTRAINT skill_pk PRIMARY KEY (id)
);

CREATE TABLE schema1.employee_skill (
	id integer NOT NULL AUTO_INCREMENT,
	employee_id integer,
	skill_id integer,
	CONSTRAINT employee_skill_pk PRIMARY KEY (id)
);

CREATE TABLE schema1.vehicle (
	model varchar(20) NOT NULL,
	year varchar(20) NOT NULL,
    description varchar(100),
	CONSTRAINT vehicle_pk PRIMARY KEY (model, year)
);

CREATE TABLE schema1.part (
	part_num varchar(20) NOT NULL,
	part_suffix varchar(20) NOT NULL,
	name varchar(100),
    description varchar(100),
	CONSTRAINT part_pk PRIMARY KEY (part_num, part_suffix)
);

CREATE TABLE schema1.vehicle_part (
    model varchar(20) NOT NULL,
	year varchar(20) NOT NULL,
	part_num varchar(20) NOT NULL,
	part_suffix varchar(20) NOT NULL,
	quantity integer NOT NULL,
	CONSTRAINT vehicle_part_pk PRIMARY KEY (model, year, part_num, part_suffix)
);

CREATE TABLE schema1.post (
    id integer NOT NULL AUTO_INCREMENT,
	user_id integer NOT NULL,
	title varchar(100),
	message varchar(100),
	CONSTRAINT post_pk PRIMARY KEY (id, user_id)
);

CREATE TABLE schema1.post_multigeneratedids (
    id integer NOT NULL AUTO_INCREMENT,
	user_id integer NOT NULL,
	group_id VARCHAR(36) UNIQUE DEFAULT (UUID()),
	title varchar(100),
	message varchar(100),
	CONSTRAINT post_multigeneratedids_pk PRIMARY KEY (id, user_id, group_id)
);


CREATE TABLE schema1.post_compositeid_with_enum (
    id integer NOT NULL AUTO_INCREMENT,
	group_enum varchar(100) NOT NULL,
	title varchar(100),
	message varchar(100),
	CONSTRAINT post_compositeid_with_enum_pk PRIMARY KEY (id, group_enum)
);

CREATE TABLE schema1.tax_payer (
    company_id integer NOT NULL,
    employee_id integer NOT NULL,
    full_name VARCHAR(100),
    CONSTRAINT tax_payer_pk PRIMARY KEY (company_id, employee_id)
);

CREATE TABLE schema1.tax_profile (
    company_id integer NOT NULL,
    employee_id integer NOT NULL,
    tax_code VARCHAR(20),
    filing_status VARCHAR(20),
    CONSTRAINT tax_profile_pk PRIMARY KEY (company_id, employee_id)
);

CREATE TABLE schema1.`tableName with space` (
    `id with space` integer NOT NULL AUTO_INCREMENT,
	group_enum varchar(100) NOT NULL,
	`columnName with space` varchar(100),
	`columnNameMixedCase` varchar(100),
	user_name varchar(100),
	CONSTRAINT table_name_with_space_pk PRIMARY KEY (`id with space`, group_enum)
);

CREATE TABLE schema1.related_to_tablenamewithspace (
    id integer NOT NULL AUTO_INCREMENT,
    tablenamewithspace_id integer NOT NULL,
	group_enum varchar(100) NOT NULL,
	description varchar(100),
	CONSTRAINT related_to_tablenamewithspace_pk PRIMARY KEY (id)
);


