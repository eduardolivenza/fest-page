-- The shop now opens weekdays 9:00–13:00 and 17:00–19:00, and its address carries the unit number (Local 1G1).
-- Fix the FAQ answers seeded by V6/V7 wherever those exact phrases still appear (the FAQ is editable in the back
-- office, so nothing else is touched). Data only: backwards compatible.
UPDATE "Faq"
SET "answerCa"  = REPLACE(REPLACE("answerCa", 'de 10:00 a 14:00 i de 16:30 a 20:00', 'de 9:00 a 13:00 i de 17:00 a 19:00'),
                          'Carrer Lluís Homs, 3, 43800', 'Carrer Lluís Homs, 3 (Local 1G1), 43800'),
    "answerEs"  = REPLACE(REPLACE("answerEs", 'de 10:00 a 14:00 y de 16:30 a 20:00', 'de 9:00 a 13:00 y de 17:00 a 19:00'),
                          'Carrer Lluís Homs, 3, 43800', 'Carrer Lluís Homs, 3 (Local 1G1), 43800'),
    "updatedAt" = CURRENT_TIMESTAMP
WHERE "answerCa" LIKE '%de 10:00 a 14:00 i de 16:30 a 20:00%' OR "answerEs" LIKE '%de 10:00 a 14:00 y de 16:30 a 20:00%'
   OR "answerCa" LIKE '%Carrer Lluís Homs, 3, 43800%' OR "answerEs" LIKE '%Carrer Lluís Homs, 3, 43800%';
