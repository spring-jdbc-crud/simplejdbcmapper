CREATE TABLE orders(
    id bigint IDENTITY(1,1) NOT NULL,
	order_date datetime NULL,
	customer_id int NULL,
	status varchar(100) NULL,
	created_on datetime NULL,
	created_by varchar(100) NULL,
	updated_on datetime NULL,
	updated_by varchar(100) NULL,
	version int NULL,
	last_mapped_col varchar(100),
	CONSTRAINT order_pk PRIMARY KEY (id)
);

CREATE TABLE order_line (
	order_line_id int IDENTITY(1,1) NOT NULL,
	order_id int NOT NULL,
	product_id int,
	num_of_units int,
	last_mapped_col varchar(100),
	CONSTRAINT order_line_pk PRIMARY KEY (order_line_id)
);

CREATE TABLE customer (
	id int IDENTITY(1,1) NOT NULL,
	first_name varchar(100),
	last_name varchar(100) NOT NULL,
	CONSTRAINT customer_pk PRIMARY KEY (id)
);

CREATE TABLE product (
	id int NOT NULL,
	name varchar(100) NOT NULL,
	cost numeric(10,3) NULL,
	description varchar(100) NULL,
	created_on datetime NULL,
	created_by varchar(100) NULL,
	updated_on datetime NULL,
	updated_by varchar(100) NULL,
	version int NULL,
	last_mapped_col varchar(100),
	CONSTRAINT product_pk PRIMARY KEY (id)
);


CREATE TABLE person (
	person_id varchar(100) NOT NULL,
	first_name varchar(100) NOT NULL,
	last_name varchar(100) NOT NULL,
	created_on datetime NULL,
	created_by varchar(100) NULL,
	updated_on datetime NULL,
	updated_by varchar(100) NULL,
	version int NULL,
	CONSTRAINT person_pk PRIMARY KEY (person_id)
);

CREATE TABLE type_check (
   id int IDENTITY(1,1) NOT NULL,
   local_date_data date,
   java_util_date_data date,
   local_date_time_data datetime,
   java_util_date_dt_data datetime,
   big_decimal_data numeric(10,2),
   boolean_val bit,
   string_enum varchar(100),
   offset_date_time_data datetimeoffset,
   image VARBINARY(MAX),
   clob_data VARCHAR(MAX)
);

CREATE TABLE annotation_check (
   id int NOT NULL,  
   id2 int,
   something varchar(100),
   created_on1 datetime,
   created_on2 datetime,
   created_by1 varchar(100),
   created_by2 varchar(100),
   updated_on1 datetime,
   updated_on2 datetime,
   updated_by1 varchar(100),
   updated_by2 varchar(100),
   version1 int,
   version2 int,

   CONSTRAINT annotation_check_pk PRIMARY KEY (id)
);

CREATE TABLE no_id_object (
   something varchar(100)
);

CREATE TABLE employee (
	id int IDENTITY(1,1) NOT NULL,
	first_name varchar(100) NOT NULL,
	last_name varchar(100) NOT NULL,
	CONSTRAINT employee_pk PRIMARY KEY (id)
);

CREATE TABLE skill (
	id int IDENTITY(1,1) NOT NULL,
	name varchar(100) NOT NULL,
	CONSTRAINT skill_pk PRIMARY KEY (id)
);

CREATE TABLE employee_skill (
	id int IDENTITY(1,1) NOT NULL,
	employee_id integer,
	skill_id integer,
	CONSTRAINT employee_skill_pk PRIMARY KEY (id)
);

CREATE VIEW person_view AS
SELECT person_id, first_name, last_name
FROM person;


CREATE TABLE vehicle (
	model varchar(20) NOT NULL,
	year varchar(20) NOT NULL,
    description varchar(100),
	CONSTRAINT vehicle_pk PRIMARY KEY (model, year)
);

CREATE TABLE part (
	part_num varchar(20) NOT NULL,
	part_suffix varchar(20) NOT NULL,
	name varchar(100),
    description varchar(100),
	CONSTRAINT part_pk PRIMARY KEY (part_num, part_suffix)
);

CREATE TABLE vehicle_part (
    model varchar(20) NOT NULL,
	year varchar(20) NOT NULL,
	part_num varchar(20) NOT NULL,
	part_suffix varchar(20) NOT NULL,
	quantity integer NOT NULL,
	CONSTRAINT vehicle_part_pk PRIMARY KEY (model, year, part_num, part_suffix)
);

CREATE TABLE post (
    id int IDENTITY(1,1) NOT NULL,
	user_id integer NOT NULL,
	title varchar(100),
	message varchar(100),
	CONSTRAINT post_pk PRIMARY KEY (id, user_id)
);

CREATE TABLE post_multigeneratedids (
    id int IDENTITY(1,1) NOT NULL,
	user_id integer NOT NULL,
	group_id UNIQUEIDENTIFIER DEFAULT NEWID(),
	title varchar(100),
	message varchar(100),
	CONSTRAINT post_multigeneratedids_pk PRIMARY KEY (id, user_id, group_id)
);

CREATE TABLE post_compositeid_with_enum (
    id int IDENTITY(1,1) NOT NULL,
	group_enum varchar(100) NOT NULL,
	title varchar(100),
	message varchar(100),
	CONSTRAINT post_compositeid_with_enum_pk PRIMARY KEY (id, group_enum)
);

CREATE TABLE tax_payer (
    company_id integer NOT NULL,
    employee_id integer NOT NULL,
    full_name VARCHAR(100),
    CONSTRAINT tax_payer_pk PRIMARY KEY (company_id, employee_id)
);

CREATE TABLE tax_profile (
    company_id integer NOT NULL,
    employee_id integer NOT NULL,
    tax_code VARCHAR(20),
    filing_status VARCHAR(20),
    CONSTRAINT tax_profile_pk PRIMARY KEY (company_id, employee_id)
);

CREATE TABLE "tableName with space" (
    "id with space" int IDENTITY(1,1) NOT NULL,
	group_enum varchar(100) NOT NULL,
	"columnName with space" varchar(100),
	"columnNameMixedCase" varchar(100),
	user_name varchar(100),
	CONSTRAINT table_name_with_space_pk PRIMARY KEY ("id with space", group_enum)
);

CREATE TABLE related_to_tablenamewithspace (
    id int IDENTITY(1,1) NOT NULL,
    tablenamewithspace_id integer NOT NULL,
	group_enum varchar(100) NOT NULL,
	description varchar(100),
	CONSTRAINT related_to_tablenamewithspace_pk PRIMARY KEY (id)
);



