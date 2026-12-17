
INSERT INTO SCHEMA1.orders
(order_date, customer_id, status, created_on, created_by, updated_on, updated_by, version, last_mapped_col)
VALUES(to_timestamp('2026-01-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'),  1, 'IN PROCESS', to_timestamp('2026-01-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', to_timestamp('2026-01-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', 1, 'order last col');

INSERT INTO SCHEMA1.orders
(order_date, customer_id, status, created_on, created_by, updated_on, updated_by,  version, last_mapped_col)
VALUES(to_timestamp('2026-02-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'),  2, 'IN PROCESS',to_timestamp('2026-02-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', to_timestamp('2026-02-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', 1, 'order last col');

INSERT INTO SCHEMA1.orders
(order_date, created_on, created_by, updated_on, updated_by,  version, last_mapped_col)
VALUES(to_timestamp('2026-03-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), to_timestamp('2026-03-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', to_timestamp('2026-03-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', 1, 'order last col');

INSERT INTO SCHEMA1.orders
(order_date, created_on, created_by, updated_on, updated_by,  version, last_mapped_col)
VALUES(to_timestamp('2026-04-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), to_timestamp('2026-04-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', to_timestamp('2026-04-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', 1, 'order last col');


INSERT INTO SCHEMA1.order_line
(order_id, product_id, num_of_units, last_mapped_col)
VALUES(1, 1, 10, 'orderline last col');

INSERT INTO SCHEMA1.order_line
(order_id, product_id, num_of_units, last_mapped_col)
VALUES(1, 2, 5, 'orderline last col');

INSERT INTO SCHEMA1.order_line
(order_id, product_id, num_of_units, last_mapped_col)
VALUES(2, 3, 1, 'orderline last col');

INSERT INTO SCHEMA1.order_line
(order_id, last_mapped_col)
VALUES(4, 'orderline last col');


INSERT INTO SCHEMA1.customer
(first_name, last_name)
VALUES( 'tony', 'joe');
INSERT INTO SCHEMA1.customer
(first_name, last_name)
VALUES('jane', 'doe');

INSERT INTO SCHEMA1.customer
(first_name, last_name)
VALUES('customer 3 test for property update', 'customer 3 last name');

INSERT INTO SCHEMA1.customer
(first_name, last_name)
VALUES('customer 4 test for no updateInfo and no version test', 'customer 4 last name');

INSERT INTO SCHEMA1.customer
(first_name, last_name)
VALUES(null, 'customer 5 last name whose first name is null');

INSERT INTO SCHEMA1.product
(id, name, cost, description, created_on, created_by, updated_on, updated_by, version, last_mapped_col)
VALUES(1, 'shoes', 95.00,'some description', to_timestamp('2020-06-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', to_timestamp('2020-06-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', 1, 'product last col');

INSERT INTO SCHEMA1.product
(id, name, cost, created_on, created_by, updated_on, updated_by, version, last_mapped_col)
VALUES(2, 'socks', 4.55,to_timestamp('2020-06-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', to_timestamp('2020-06-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', 1, 'product last col');

INSERT INTO SCHEMA1.product
(id, name, cost, created_on, created_by, updated_on, updated_by, version, last_mapped_col)
VALUES(3, 'laces', 1.25,to_timestamp('2020-06-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', to_timestamp('2020-06-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', 1, 'product last col');

INSERT INTO SCHEMA1.product
(id, name, cost, created_on, created_by, updated_on, updated_by, version, last_mapped_col)
VALUES(4, 'product4 for delete test', 1.25,to_timestamp('2020-06-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', to_timestamp('2020-06-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', 1, 'product last col');

INSERT INTO SCHEMA1.product
(id, name, cost, created_on, created_by, updated_on, updated_by, version, last_mapped_col)
VALUES(5, 'product5 for delete test', 1.25,to_timestamp('2020-06-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', to_timestamp('2020-06-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', 1, 'product last col');


INSERT INTO SCHEMA1.product
(id, name, cost, created_on, created_by, updated_on, updated_by, version, last_mapped_col)
VALUES(6, 'product 6 update test', 2.45,to_timestamp('2020-06-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', to_timestamp('2020-06-20 00:00:00', 'YYYY-MM-DD HH24:MI:SS'), 'system', 1, 'product last col');


INSERT INTO SCHEMA1.person
(person_id, first_name, last_name)
VALUES( 'person101', 'mike', 'smith');


INSERT INTO schema1.employee
(last_name, first_name)
VALUES ('emp1 last', 'emp1 first');

INSERT INTO schema1.employee
(last_name, first_name)
VALUES ('emp2 last', 'emp2 first');

INSERT INTO schema1.employee
(last_name, first_name)
VALUES ('emp3 last', 'emp3 first');

INSERT INTO schema1.employee
(last_name, first_name)
VALUES ('emp4 last', 'emp4 first');

INSERT INTO schema1.skill
(name)
VALUES ('java');

INSERT INTO schema1.skill
(name)
VALUES ('spring');

INSERT INTO schema1.skill
(name)
VALUES ('typescript');

INSERT INTO schema1.skill
(name)
VALUES ('ruby');


INSERT INTO schema1.employee_skill
(employee_id, skill_id)
VALUES (1, 1);

INSERT INTO schema1.employee_skill
(employee_id, skill_id)
VALUES (1, 2);

INSERT INTO schema1.employee_skill
(employee_id, skill_id)
VALUES (3, 2);

INSERT INTO schema1.employee_skill
(employee_id, skill_id)
VALUES (3, 3);

INSERT INTO schema1.employee_skill
(employee_id, skill_id)
VALUES (3, 4);

INSERT INTO schema1.vehicle
(model, year, description)
VALUES ('f150', '2026', 'ford truck');
INSERT INTO schema1.vehicle
(model, year, description)
VALUES ('mustang', '2027', 'muscle car');

INSERT INTO schema1.part
(part_num, part_suffix, name, description)
VALUES ('part01', 'part01-suffix', 'part01-name', 'part01-description');
INSERT INTO schema1.part
(part_num, part_suffix, name, description)
VALUES ('part02', 'part02-suffix', 'part02-name', 'part02-description');
INSERT INTO schema1.part
(part_num, part_suffix, name, description)
VALUES ('part03', 'part03-suffix', 'part03-name', 'part03-description');
INSERT INTO schema1.part
(part_num, part_suffix, name, description)
VALUES ('part04', 'part04-suffix', 'part04-name', 'part04-description');
INSERT INTO schema1.part
(part_num, part_suffix, name, description)
VALUES ('part05', 'part05-suffix', 'part05-name', 'part05-description');

INSERT INTO schema1.vehicle_part
(model, year, part_num, part_suffix, quantity)
VALUES ('f150', '2026', 'part01', 'part01-suffix',1);
INSERT INTO schema1.vehicle_part
(model, year, part_num, part_suffix, quantity)
VALUES ('f150', '2026', 'part02', 'part02-suffix',2);
INSERT INTO schema1.vehicle_part
(model, year, part_num, part_suffix, quantity)
VALUES ('f150', '2026', 'part03', 'part03-suffix',3);
INSERT INTO schema1.vehicle_part
(model, year, part_num, part_suffix, quantity)
VALUES ('f150', '2026', 'part04', 'part04-suffix',4);
INSERT INTO schema1.vehicle_part
(model, year, part_num, part_suffix, quantity)
VALUES ('mustang', '2027', 'part04', 'part04-suffix',4);
INSERT INTO schema1.vehicle_part
(model, year, part_num, part_suffix, quantity)
VALUES ('mustang', '2027', 'part05', 'part05-suffix',5);

INSERT INTO schema1.tax_payer
(company_id, employee_id, full_name)
VALUES (1, 1, '1-1-name');
INSERT INTO schema1.tax_payer
(company_id, employee_id, full_name)
VALUES (1, 2, '1-2-name');
INSERT INTO schema1.tax_payer
(company_id, employee_id, full_name)
VALUES (2, 11, '2-11-name');

INSERT INTO schema1.tax_profile
(company_id, employee_id, tax_code, filing_status)
VALUES (1, 1, '1-1-taxcode', '1-1-filingstatus');
INSERT INTO schema1.tax_profile
(company_id, employee_id, tax_code, filing_status)
VALUES (1, 2, '1-2-taxcode', '1-2-filingstatus');
INSERT INTO schema1.tax_profile
(company_id, employee_id, tax_code, filing_status)
VALUES (2, 11, '2-11-taxcode', '2-11-filingstatus');
