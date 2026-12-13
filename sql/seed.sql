-- ============================================================
-- OffTrack Emergency Route Navigation - MySQL Seed Data
-- ============================================================

USE offtrack_db;

-- Demo users
INSERT IGNORE INTO users (email, password, full_name, role) VALUES
('dispatcher@chitkara.edu.in', 'dispatch123', 'Emergency Dispatcher', 'Dispatcher'),
('admin@chitkara.edu.in', 'admin123', 'Campus Administrator', 'Campus Admin'),
('himanshu@chitkara.edu.in', 'offtrack123', 'Himanshu Garg', 'Dispatcher');

-- 25 Campus locations
INSERT IGNORE INTO locations (id, name, location_type, lat, lng, is_medical_centre) VALUES
('A', 'Main Gate', 'GATE', 30.51450, 76.65960, FALSE),
('B', 'Pie Girls Hostel', 'HOSTEL', 30.51472, 76.66218, FALSE),
('C', 'Le Corbusier Block', 'BUILDING', 30.51728, 76.66053, FALSE),
('D', 'Library', 'BUILDING', 30.51770, 76.66010, FALSE),
('E', 'Turing Block', 'BUILDING', 30.51625, 76.66050, FALSE),
('F', 'Neelam Hospital', 'MEDICAL_CENTRE', 30.51780, 76.65734, TRUE),
('G', 'Martin Luther Block', 'BUILDING', 30.51395, 76.66043, FALSE),
('H', 'Rockefeller Block', 'BUILDING', 30.51395, 76.65982, FALSE),
('I', 'Newton Block', 'BUILDING', 30.51644, 76.65921, FALSE),
('J', 'De Morgan Block', 'BUILDING', 30.51568, 76.65951, FALSE),
('K', 'Einstein Hall (Galileo Block)', 'BUILDING', 30.51584, 76.66116, FALSE),
('L', 'Pythagoras Block', 'BUILDING', 30.51507, 76.65909, FALSE),
('M', 'Galileo Block', 'BUILDING', 30.51580, 76.66109, FALSE),
('N', 'Park', 'PARK', 30.51725, 76.65953, FALSE),
('O', 'Hall', 'HALL', 30.51535, 76.65941, FALSE),
('P', 'Square 1 Food Court', 'FOOD_COURT', 30.51492, 76.65981, FALSE),
('Q', 'Boys Hostel', 'HOSTEL', 30.51365, 76.66163, FALSE),
('R', 'Exploratorium', 'FACILITY', 30.51580, 76.65714, FALSE),
('S', 'Sportorium', 'FACILITY', 30.51577, 76.65811, FALSE),
('T', 'Football Ground', 'FACILITY', 30.51668, 76.65800, FALSE),
('U', 'Volleyball Court', 'FACILITY', 30.51610, 76.65866, FALSE),
('V', 'Edison Block', 'BUILDING', 30.51645, 76.66000, FALSE),
('W', 'Fleming Block', 'BUILDING', 30.51570, 76.66065, FALSE),
('X', 'Admissions Block', 'BUILDING', 30.51773, 76.65898, FALSE),
('Y', 'T-point', 'JUNCTION', 30.51457, 76.66045, FALSE);

-- 28 Campus roads
INSERT IGNORE INTO roads (id, first_location_id, second_location_id, is_blocked) VALUES
('R1', 'A', 'H', FALSE),
('R2', 'H', 'G', FALSE),
('R3', 'G', 'Q', FALSE),
('R6', 'M', 'K', FALSE),
('R7', 'K', 'E', FALSE),
('R8', 'E', 'D', FALSE),
('R9', 'D', 'F', FALSE),
('R10', 'D', 'N', FALSE),
('R11', 'N', 'I', FALSE),
('R12', 'I', 'J', FALSE),
('R13', 'J', 'O', FALSE),
('R14', 'O', 'P', FALSE),
('R15', 'P', 'L', FALSE),
('R16', 'L', 'A', FALSE),
('R17', 'D', 'C', FALSE),
('R18', 'C', 'X', FALSE),
('R19', 'E', 'V', FALSE),
('R20', 'E', 'W', FALSE),
('R21', 'L', 'U', FALSE),
('R22', 'U', 'T', FALSE),
('R23', 'T', 'S', FALSE),
('R24', 'S', 'R', FALSE),
('R25', 'C', 'E', FALSE),
('R26', 'V', 'I', FALSE),
('R27', 'B', 'Y', FALSE),
('R28', 'Y', 'G', FALSE),
('R29', 'Y', 'P', FALSE),
('R30', 'C', 'L', FALSE);
