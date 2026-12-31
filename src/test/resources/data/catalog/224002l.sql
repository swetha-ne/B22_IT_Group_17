-- Run once on the dedicated, freshly migrated test schema.
USE qa_g17_224002l;
START TRANSACTION;
INSERT INTO categories (id, name, parent_id, created_at) VALUES
(1,'Outdoor',NULL,NOW()),(2,'Indoor',NULL,NOW()),
(3,'Herbs',1,NOW()),(4,'Vines',2,NOW()),(5,'Ferns',2,NOW());
INSERT INTO plants (id, name, category_id, price, quantity, created_at) VALUES
(1,'Mint',5,11.00,1,NOW()),(2,'Lime',4,5.50,4,NOW()),(3,'Kale',3,1.50,9,NOW()),
(4,'Jade',5,9.00,6,NOW()),(5,'Iris',4,13.00,7,NOW()),(6,'Holly',3,6.00,8,NOW()),
(7,'Grape',5,2.00,3,NOW()),(8,'Fig',4,8.00,2,NOW()),(9,'Elm',3,4.75,6,NOW()),
(10,'Dill',5,10.00,5,NOW()),(11,'Cedar',4,3.25,4,NOW()),(12,'Basil',3,12.00,1,NOW()),
(13,'Aster',5,7.50,0,NOW());
COMMIT;
