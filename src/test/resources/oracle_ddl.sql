CREATE TABLE SCHEMA1.orders (
	id NUMBER GENERATED ALWAYS AS IDENTITY,
	order_date timestamp NULL,
	customer_id NUMBER NULL,
	status varchar(100) NULL,
	created_on timestamp NULL,
	created_by varchar(100) NULL,
	updated_on timestamp NULL,
	updated_by varchar(100) NULL,
	version NUMBER NULL,
	last_mapped_col varchar(100),
	CONSTRAINT order_pk PRIMARY KEY (id)
);

CREATE TABLE SCHEMA1.order_line (
	order_line_id NUMBER GENERATED ALWAYS AS IDENTITY,
	order_id NUMBER NOT NULL,
	product_id NUMBER,
	num_of_units NUMBER,
	last_mapped_col varchar(100),
	CONSTRAINT order_line_pk PRIMARY KEY (order_line_id)
);

CREATE TABLE SCHEMA1.customer (
	id NUMBER GENERATED ALWAYS AS IDENTITY,
	first_name varchar(100),
	last_name varchar(100) NOT NULL,
	CONSTRAINT customer_pk PRIMARY KEY (id)
);

CREATE TABLE SCHEMA1.product (
	id integer NOT NULL,
	name varchar(100) NOT NULL,
	cost NUMBER(10,3) NULL,
	description varchar(100) NULL,
	created_on timestamp NULL,
	created_by varchar(100) NULL,
	updated_on timestamp NULL,
	updated_by varchar(100) NULL,
	version NUMBER NULL,
	last_mapped_col varchar(100),
	CONSTRAINT product_pk PRIMARY KEY (id)
);


CREATE TABLE SCHEMA1.person (
	person_id varchar(100) NOT NULL,
	first_name varchar(100) NOT NULL,
	last_name varchar(100) NOT NULL,
	created_on timestamp NULL,
	created_by varchar(100) NULL,
	updated_on timestamp NULL,
	updated_by varchar(100) NULL,
	version NUMBER NULL,
	CONSTRAINT person_pk PRIMARY KEY (person_id)
);

CREATE VIEW schema1.person_view AS
SELECT person_id, first_name, last_name
FROM schema1.person;


CREATE TABLE SCHEMA1.type_check (
   id NUMBER GENERATED ALWAYS AS IDENTITY,
   local_date_data date,
   java_util_date_data date,
   local_date_time_data timestamp,
   java_util_date_ts_data timestamp,
   big_decimal_data number(10,2),
   string_enum varchar(100),
   image blob,
   clob_data clob,
   clob_data_str clob,
   nclob_data nclob,
   offset_date_time_data timestamp with time zone
);

CREATE TABLE SCHEMA1.annotation_check (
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

CREATE TABLE SCHEMA1.no_id_object (
   something varchar(100)
);

CREATE TABLE SCHEMA1.employee (
	id NUMBER GENERATED ALWAYS AS IDENTITY,
	first_name varchar(100) NOT NULL,
	last_name varchar(100) NOT NULL,
	CONSTRAINT employee_pk PRIMARY KEY (id)
);

CREATE TABLE SCHEMA1.skill (
	id NUMBER GENERATED ALWAYS AS IDENTITY,
	name varchar(100) NOT NULL,
	CONSTRAINT skill_pk PRIMARY KEY (id)
);

CREATE TABLE SCHEMA1.employee_skill (
	id NUMBER GENERATED ALWAYS AS IDENTITY,
	employee_id integer,
	skill_id integer,
	CONSTRAINT employee_skill_pk PRIMARY KEY (id)
);

CREATE TABLE SCHEMA1.vehicle (
	model varchar(20) NOT NULL,
	year varchar(20) NOT NULL,
    description varchar(100),
	CONSTRAINT vehicle_pk PRIMARY KEY (model, year)
);

CREATE TABLE SCHEMA1.part (
	part_num varchar(20) NOT NULL,
	part_suffix varchar(20) NOT NULL,
	name varchar(100),
    description varchar(100),
	CONSTRAINT part_pk PRIMARY KEY (part_num, part_suffix)
);

CREATE TABLE SCHEMA1.vehicle_part (
    model varchar(20) NOT NULL,
	year varchar(20) NOT NULL,
	part_num varchar(20) NOT NULL,
	part_suffix varchar(20) NOT NULL,
	quantity integer NOT NULL,
	CONSTRAINT vehicle_part_pk PRIMARY KEY (model, year, part_num, part_suffix)
);

CREATE TABLE SCHEMA1.post (
    id NUMBER GENERATED ALWAYS AS IDENTITY,
	user_id integer NOT NULL,
	title varchar(100),
	message varchar(100),
	CONSTRAINT post_pk PRIMARY KEY (id, user_id)
);

CREATE SEQUENCE group_id_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE SCHEMA1.post_multigeneratedids (
    id NUMBER GENERATED ALWAYS AS IDENTITY,
	user_id integer NOT NULL,
	group_id NUMBER DEFAULT group_id_seq.NEXTVAL NOT NULL,
	title varchar(100),
	message varchar(100),
	CONSTRAINT post_multigeneratedids_pk PRIMARY KEY (id, user_id, group_id)
);

CREATE TABLE SCHEMA1.post_compositeid_with_enum (
    id NUMBER GENERATED ALWAYS AS IDENTITY,
	group_enum varchar(100) NOT NULL,
	title varchar(100),
	message varchar(100),
	CONSTRAINT post_compositeid_with_enum_pk PRIMARY KEY (id, group_enum)
);

CREATE TABLE SCHEMA1.tax_payer (
    company_id integer NOT NULL,
    employee_id integer NOT NULL,
    full_name VARCHAR(100),
    CONSTRAINT tax_payer_pk PRIMARY KEY (company_id, employee_id)
);

CREATE TABLE SCHEMA1.tax_profile (
    company_id integer NOT NULL,
    employee_id integer NOT NULL,
    tax_code VARCHAR(20),
    filing_status VARCHAR(20),
    CONSTRAINT tax_profile_pk PRIMARY KEY (company_id, employee_id)
);

CREATE TABLE SCHEMA1."TABLENAME WITH SPACE" (
    ID NUMBER GENERATED ALWAYS AS IDENTITY,
	GROUP_ENUM varchar(100) NOT NULL,
	"COLUMNNAME WITH SPACE" varchar(100),
	"columnNameMixedCase" varchar(100),
	USER_NAME varchar(100),
	CONSTRAINT table_name_with_space_pk PRIMARY KEY (ID, group_enum)
);

CREATE TABLE SCHEMA1.related_to_tablenamewithspace (
    id NUMBER GENERATED ALWAYS AS IDENTITY,
    tablenamewithspace_id integer NOT NULL,
	group_enum varchar(100) NOT NULL,
	description varchar(100),
	CONSTRAINT related_to_tablenamewithspace_pk PRIMARY KEY (id)
);

