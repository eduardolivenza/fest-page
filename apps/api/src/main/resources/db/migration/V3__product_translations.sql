-- Product names and descriptions in other languages. "Product"."name"/"description" stay the base text in
-- Spanish (the language the catalogue was written in); this table holds the other languages by locale
-- (Catalan, 'ca', for now). A missing row or NULL column means "show the Spanish text".
-- New table only: backwards compatible with the previous api version.
CREATE TABLE "ProductTranslation" (
    "productId" TEXT NOT NULL,
    "locale" TEXT NOT NULL,
    "name" TEXT,
    "description" TEXT,

    CONSTRAINT "ProductTranslation_pkey" PRIMARY KEY ("productId", "locale")
);

ALTER TABLE "ProductTranslation" ADD CONSTRAINT "ProductTranslation_productId_fkey"
    FOREIGN KEY ("productId") REFERENCES "Product"("id") ON DELETE CASCADE ON UPDATE CASCADE;
