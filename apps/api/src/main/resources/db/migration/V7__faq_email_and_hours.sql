-- The shop's contact email is now contact@fest.cat, and it no longer opens on Saturdays. V6 seeded the FAQ with the
-- old email and Saturday-morning hours; fix them wherever they still appear (the FAQ is editable in the back office,
-- so only those exact phrases are replaced). Data only: backwards compatible.
UPDATE "Faq"
SET "answerCa"  = REPLACE(REPLACE("answerCa", 'info@fest.cat', 'contact@fest.cat'),
                          'Dissabte, de 10:00 a 14:00. Diumenge, tancat.', 'Dissabte i diumenge, tancat.'),
    "answerEs"  = REPLACE(REPLACE("answerEs", 'info@fest.cat', 'contact@fest.cat'),
                          'Sábado, de 10:00 a 14:00. Domingo, cerrado.', 'Sábado y domingo, cerrado.'),
    "updatedAt" = CURRENT_TIMESTAMP
WHERE "answerCa" LIKE '%info@fest.cat%' OR "answerEs" LIKE '%info@fest.cat%'
   OR "answerCa" LIKE '%Dissabte, de 10:00 a 14:00. Diumenge, tancat.%'
   OR "answerEs" LIKE '%Sábado, de 10:00 a 14:00. Domingo, cerrado.%';
