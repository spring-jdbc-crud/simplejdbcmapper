CREATE SCHEMA IF NOT EXISTS schema1;

CREATE TABLE schema1.orders (
	id bigserial NOT NULL,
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
	order_line_id serial NOT NULL,
	order_id bigint NOT NULL,
	product_id integer,
	num_of_units integer,
	last_mapped_col varchar(100),
	CONSTRAINT order_line_pk PRIMARY KEY (order_line_id)
);

CREATE TABLE schema1.customer (
	id serial NOT NULL,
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
   id serial NOT NULL,
   local_date_data date,
   java_util_date_data date,
   local_date_time_data timestamp,
   java_util_date_ts_data timestamp,
   big_decimal_data numeric(10,2),
   boolean_val boolean,
   image bytea,
   clob_data text,
   string_enum varchar(100),
   offset_date_time_data TIMESTAMP WITH TIME ZONE,
   instant_data timestamptz,
   some_uuid UUID,
   short_data smallint,
   integer_data integer,
   float_data float4,
   double_data float8,
   java_sql_date_data date,
   java_sql_time_data time,
   java_sql_timestamp_data TIMESTAMP,
   number_data float8,
   CONSTRAINT type_check_pk PRIMARY KEY (id)
);


CREATE TABLE schema1.annotation_check (
   id serial NOT NULL,  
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
   version2 integer,

   CONSTRAINT annotation_check_pk PRIMARY KEY (id)
);

CREATE TABLE schema1.no_id_object (
   something varchar(100)
);


CREATE TABLE schema1.employee (
	id serial NOT NULL,
	first_name varchar(100) NOT NULL,
	last_name varchar(100) NOT NULL,
	CONSTRAINT employee_pk PRIMARY KEY (id)
);

CREATE TABLE schema1.skill (
	id serial NOT NULL,
	name varchar(100) NOT NULL,
	CONSTRAINT skill_pk PRIMARY KEY (id)
);

CREATE TABLE schema1.employee_skill (
	id serial NOT NULL,
	employee_id integer,
	skill_id integer,
	CONSTRAINT employee_skill_pk PRIMARY KEY (id)
);


CREATE TABLE schema1.uuid_table (
    id UUID DEFAULT uuidv7(),
    data varchar(100),
	CONSTRAINT table_with_autoincrement_uuid_pk PRIMARY KEY (id)
);

CREATE TABLE schema1.id_offsetdatetime (
   id TIMESTAMP WITH TIME ZONE NOT NULL,
   comments varchar(100),
   CONSTRAINT id_sqltype_overridden_pk PRIMARY KEY (id)
);

CREATE TABLE schema1.jsonb_data (
	id serial NOT NULL,
	product_json jsonb,
	CONSTRAINT jsonb_data_pk PRIMARY KEY (id)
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
    id serial NOT NULL,
	user_id integer NOT NULL,
	title varchar(100),
	message varchar(100),
	CONSTRAINT post_pk PRIMARY KEY (id, user_id)
);

CREATE TABLE schema1.post_multigeneratedids (
    id serial NOT NULL,
	user_id integer NOT NULL,
	group_id serial NOT NULL,
	title varchar(100),
	message varchar(100),
	CONSTRAINT post_multigeneratedids_pk PRIMARY KEY (id, user_id, group_id)
);


CREATE TABLE schema1.post_compositeid_with_enum (
    id serial NOT NULL,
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


CREATE TABLE schema1."tableName with space" (
    "id with space" serial NOT NULL,
	group_enum varchar(100) NOT NULL,
	"columnName with space" varchar(100),
	"columnNameMixedCase" varchar(100),
	user_name varchar(100),
	CONSTRAINT table_name_with_space_pk PRIMARY KEY ("id with space", group_enum)
);

CREATE TABLE schema1.related_to_tablenamewithspace (
    id serial NOT NULL,
    tablenamewithspace_id integer NOT NULL,
	group_enum varchar(100) NOT NULL,
	description varchar(100),
	CONSTRAINT related_to_tablenamewithspace_pk PRIMARY KEY (id)
);





