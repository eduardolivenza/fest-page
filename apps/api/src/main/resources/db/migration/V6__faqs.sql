-- Questions of the public site's FAQ (home page, structured data, llms.txt), edited in the back office.
-- New table only: backwards compatible with the previous api version. Seeded with the questions the site showed
-- until now (they were in apps/web/src/i18n/messages.ts).
CREATE TABLE "Faq" (
    "id" TEXT NOT NULL,
    "position" INTEGER NOT NULL,
    "questionCa" TEXT NOT NULL,
    "answerCa" TEXT NOT NULL,
    "questionEs" TEXT NOT NULL,
    "answerEs" TEXT NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "Faq_pkey" PRIMARY KEY ("id")
);

INSERT INTO "Faq" ("id", "position", "questionCa", "answerCa", "questionEs", "answerEs") VALUES
    ('faq-where', 0,
     'On és la botiga Fest Descans?',
     'Sóm al Carrer Lluís Homs, 3, 43800 Valls (Tarragona). Ens pots trucar al +34 977 608 088 o escriure a info@fest.cat.',
     '¿Dónde está la tienda Fest Descans?',
     'Estamos en el Carrer Lluís Homs, 3, 43800 Valls (Tarragona). Puedes llamarnos al +34 977 608 088 o escribir a info@fest.cat.'),
    ('faq-hours', 1,
     'Quin horari té la botiga?',
     'De dilluns a divendres, de 10:00 a 14:00 i de 16:30 a 20:00. Dissabte, de 10:00 a 14:00. Diumenge, tancat.',
     '¿Qué horario tiene la tienda?',
     'De lunes a viernes, de 10:00 a 14:00 y de 16:30 a 20:00. Sábado, de 10:00 a 14:00. Domingo, cerrado.'),
    ('faq-tryout', 2,
     'Puc provar els matalassos abans de comprar-los?',
     'Sí. Tenim una exposició permanent amb més de 30 models de matalassos i somiers perquè els provis a la botiga abans de decidir.',
     '¿Puedo probar los colchones antes de comprarlos?',
     'Sí. Tenemos una exposición permanente con más de 30 modelos de colchones y somieres para que los pruebes en la tienda antes de decidir.'),
    ('faq-products', 3,
     'Quins productes de descans veneu?',
     'Matalassos (viscoelàstic, làtex natural i molles ensacades), somiers, canapès, somiers articulats, coixins i altres accessoris.',
     '¿Qué productos de descanso vendéis?',
     'Colchones (viscoelástico, látex natural y muelles ensacados), somieres, canapés, somieres articulados, almohadas y otros accesorios.'),
    ('faq-delivery', 4,
     'Porteu els matalassos i els llits a domicili?',
     'Sí. Et portem la compra a casa i te la muntem: llits, canapès, somiers i matalassos. L''entrega és gratuïta a Valls, a l''Alt Camp i a les zones properes.',
     '¿Lleváis los colchones y las camas a domicilio?',
     'Sí. Te llevamos la compra a casa y te la montamos: camas, canapés, somieres y colchones. La entrega es gratuita en Valls, el Alt Camp y zonas cercanas.'),
    ('faq-oldmattress', 5,
     'Us podeu endur el matalàs vell?',
     'Sí. Quan et portem el nou, ens podem endur el matalàs vell perquè no te n''hagis de preocupar.',
     '¿Os podéis llevar el colchón viejo?',
     'Sí. Cuando te llevamos el nuevo, podemos llevarnos el colchón viejo para que no tengas que preocuparte.'),
    ('faq-advice', 6,
     'Com sé quin matalàs em convé?',
     'Vine a la botiga t''assessorem sense pressa segons com dorms, la fermesa que prefereixes i si tens molèsties d''esquena o cervicals.',
     '¿Cómo sé qué colchón me conviene?',
     'Ven a la tienda te asesoramos sin prisa según cómo duermes, la firmeza que prefieres y si tienes molestias de espalda o cervicales.');
