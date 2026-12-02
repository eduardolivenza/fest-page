export type Locale = 'ca' | 'es';

export const messages = {
  ca: {
    meta: {
      title: 'Fest Descans — Llits, Matalassos i Coixins a Valls',
      titleTemplate: '%s | Fest Descans',
      description:
        'Centre Tècnic del Descans a Valls, Tarragona. Llits, matalassos i coixins de qualitat. Assessorament personalitzat a la botiga.',
    },
    nav: {
      catalog: 'Catàleg',
      contact: 'Contacte',
    },
    footer: {
      tagline: 'Centre Tècnic del Descans.',
      since: 'Especialistes en descans des de 1999.',
      products: 'Productes',
      bedsAndCanapes: 'Llits i canapès',
      mattresses: 'Matalassos',
      pillows: 'Coixins',
      accessories: 'Accessoris',
      store: 'Botiga',
      weekdays: 'Dl – Dv',
      saturday: 'Dissabte',
      rights: 'Tots els drets reservats.',
    },
    home: {
      hero: {
        badge: 'Centre Tècnic del Descans · Valls',
        headline1: 'DORM BÉ,',
        headline2: 'DESCANSA MILLOR',
        description:
          'Especialistes en descans des de 1999. Llits, matalassos i coixins seleccionats per experts perquè cada nit sigui perfecta.',
        cta: 'Veure catàleg',
        visitStore: 'Visitar botiga',
        altShowroom: 'Showroom Fest Descans',
      },
      categories: {
        title: 'Les nostres categories',
        beds: { label: 'Llits', sub: 'Estructures, canapès i sommiers articulats' },
        mattresses: { label: 'Matalassos', sub: 'Viscoelàstic, làtex natural, molles ensacades' },
        pillows: { label: 'Coixins', sub: 'Cervicals, de fibra, de làtex i de plomes' },
      },
      featured: {
        title: 'Destacats',
        seeAll: 'Veure tots →',
      },
      gallery: {
        badge: 'La nostra botiga',
        title: 'Vine a provar,',
        titleLine2: 'no només a mirar',
        description:
          "Més de 25 anys assessorant famílies a Valls. El nostre espai està dissenyat perquè puguis provar cada producte i trobar el descans que realment necessites.",
        feature1: 'Assessorament personalitzat i sense pressa',
        feature2: 'Exposició permanent amb més de 30 models',
        bookVisit: 'Reservar visita',
        altFacade: 'Façana Fest Descans',
        altInterior: 'Interior botiga',
        altExhibition: 'Exposició matalassos',
      },
      brandStrip: {
        line1: "EL DESCANS ÉS L'EQUILIBRI",
        line2: 'DEL BENESTAR',
        address: 'Carrer Lluís Homs, 3 · 43800 Valls, Tarragona',
        directions: 'Com arribar',
        altShowroom: 'Showroom',
      },
    },
    contact: {
      title: 'Contacte',
      subtitle: "Visiteu-nos a la botiga o escriviu-nos. Estarem encantats d'assessorar-vos.",
      labels: {
        address: 'Adreça',
        phone: 'Telèfon',
        email: 'Correu',
        hours: 'Horari',
      },
      hours: {
        weekdays: 'Dilluns – Divendres',
        saturday: 'Dissabte',
        sunday: 'Diumenge',
        closed: 'Tancat',
      },
      form: {
        title: 'Envieu-nos un missatge',
        name: 'Nom',
        phone: 'Telèfon',
        email: 'Correu',
        message: 'Missatge',
        send: 'Enviar missatge',
        successTitle: 'Missatge enviat!',
        successMsg: 'Ens posarem en contacte amb vosaltres aviat.',
        error: 'Hi ha hagut un error. Torneu-ho a intentar.',
      },
      map: {
        iframeTitle: 'Ubicació de Fest Descans',
        openMaps: 'Obrir a Google Maps',
      },
    },
    products: {
      title: 'Catàleg',
      filters: {
        all: 'Tots',
        beds: 'Llits',
        mattresses: 'Matalassos',
        pillows: 'Coixins',
        accessories: 'Accessoris',
      },
      empty: 'No hi ha productes en aquesta categoria encara.',
    },
    product: {
      notFound: 'Producte no trobat',
      categories: {
        BED: 'Llit',
        MATTRESS: 'Matalàs',
        PILLOW: 'Coixí',
        ACCESSORY: 'Accessori',
      },
      from: 'Des de',
      sizes: 'Mides disponibles',
      sizeCol: 'Mida',
      priceCol: 'Preu',
      cta: 'Demanar informació / Reservar',
      visitStore: 'Visiteu la botiga per provar el producte',
      /** Search-result description when a product has none; {category} is the category label. */
      metaFallback: '{category} a Fest Descans, Centre Tècnic del Descans a Valls. Vine a provar-lo a la botiga.',
    },
  },

  es: {
    meta: {
      title: 'Fest Descans — Camas, Colchones y Almohadas en Valls',
      titleTemplate: '%s | Fest Descans',
      description:
        'Centro Técnico de descanso en Valls, Tarragona. Camas, colchones y almohadas de calidad. Asesoramiento personalizado en tienda.',
    },
    nav: {
      catalog: 'Catálogo',
      contact: 'Contacto',
    },
    footer: {
      tagline: 'Centro Técnic del Descanso.',
      since: 'Especialistas en descanso desde 1999.',
      products: 'Productos',
      bedsAndCanapes: 'Camas y canapés',
      mattresses: 'Colchones',
      pillows: 'Almohadas',
      accessories: 'Accesorios',
      store: 'Tienda',
      weekdays: 'Lun – Vie',
      saturday: 'Sábado',
      rights: 'Todos los derechos reservados.',
    },
    home: {
      hero: {
        badge: 'Centre Tècnic del Descans · Valls',
        headline1: 'DUERME BIEN,',
        headline2: 'DESCANSA MEJOR',
        description:
          'Especialistas en descanso desde 1999. Camas, colchones y almohadas seleccionados por expertos para que cada noche sea perfecta.',
        cta: 'Ver catálogo',
        visitStore: 'Visitar tienda',
        altShowroom: 'Showroom Fest Descans',
      },
      categories: {
        title: 'Nuestras categorías',
        beds: { label: 'Camas', sub: 'Estructuras, canapés y somieres articulados' },
        mattresses: { label: 'Colchones', sub: 'Viscoelástico, látex natural, muelles ensacados' },
        pillows: { label: 'Almohadas', sub: 'Cervicales, de fibra, de látex y de plumas' },
      },
      featured: {
        title: 'Destacados',
        seeAll: 'Ver todos →',
      },
      gallery: {
        badge: 'Nuestra tienda',
        title: 'Ven a probar,',
        titleLine2: 'no solo a mirar',
        description:
          'Más de 25 años asesorando a familias en Valls. Nuestro espacio está diseñado para que puedas probar cada producto y encontrar el descanso que realmente necesitas.',
        feature1: 'Asesoramiento personalizado y sin prisa',
        feature2: 'Exposición permanente con más de 30 modelos',
        bookVisit: 'Reservar visita',
        altFacade: 'Fachada Fest Descans',
        altInterior: 'Interior tienda',
        altExhibition: 'Exposición colchones',
      },
      brandStrip: {
        line1: "EL DESCANS ÉS L'EQUILIBRI",
        line2: 'DEL BENESTAR',
        address: 'Carrer Lluís Homs, 3 · 43800 Valls, Tarragona',
        directions: 'Cómo llegar',
        altShowroom: 'Showroom',
      },
    },
    contact: {
      title: 'Contacto',
      subtitle: 'Visítanos en tienda o escríbenos. Estaremos encantados de asesorarte.',
      labels: {
        address: 'Dirección',
        phone: 'Teléfono',
        email: 'Email',
        hours: 'Horario',
      },
      hours: {
        weekdays: 'Lunes – Viernes',
        saturday: 'Sábado',
        sunday: 'Domingo',
        closed: 'Cerrado',
      },
      form: {
        title: 'Envíanos un mensaje',
        name: 'Nombre',
        phone: 'Teléfono',
        email: 'Email',
        message: 'Mensaje',
        send: 'Enviar mensaje',
        successTitle: '¡Mensaje enviado!',
        successMsg: 'Nos pondremos en contacto contigo pronto.',
        error: 'Hubo un error. Inténtalo de nuevo.',
      },
      map: {
        iframeTitle: 'Ubicación de Fest Descans',
        openMaps: 'Abrir en Google Maps',
      },
    },
    products: {
      title: 'Catálogo',
      filters: {
        all: 'Todos',
        beds: 'Camas',
        mattresses: 'Colchones',
        pillows: 'Almohadas',
        accessories: 'Accesorios',
      },
      empty: 'No hay productos en esta categoría todavía.',
    },
    product: {
      notFound: 'Producto no encontrado',
      categories: {
        BED: 'Cama',
        MATTRESS: 'Colchón',
        PILLOW: 'Almohada',
        ACCESSORY: 'Accesorio',
      },
      from: 'Desde',
      sizes: 'Medidas disponibles',
      sizeCol: 'Medida',
      priceCol: 'Precio',
      cta: 'Pedir información / Reservar',
      visitStore: 'Visítanos en tienda para probar el producto',
      metaFallback: '{category} en Fest Descans, Centro Técnico del Descanso en Valls. Ven a probarlo a la tienda.',
    },
  },
} as const;

export type Messages = typeof messages.ca;
