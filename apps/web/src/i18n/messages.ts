export type Locale = 'ca' | 'es';

export const messages = {
  ca: {
    meta: {
      title: 'Fest Descans — Llits, Matalassos i Coixins a Valls',
      titleTemplate: '%s | Fest Descans',
      description:
        'Centre Tècnic del Descans a Valls, Tarragona. Llits, matalassos i coixins de qualitat. Assessorament a la botiga i entrega gratuïta amb muntatge.',
    },
    notFound: {
      title: 'Pàgina no trobada',
      text: "Aquesta pàgina no existeix o el producte ja no és al catàleg.",
      cta: 'Veure el catàleg',
    },
    nav: {
      home: 'Fest Descans, inici',
      catalog: 'Catàleg',
      contact: 'Contacte',
    },
    footer: {
      tagline: 'Centre Tècnic del Descans.',
      since: 'Especialistes en descans des de 1999.',
      products: 'Productes',
      bedsAndCanapes: 'Bases i somiers',
      mattresses: 'Matalassos',
      pillows: 'Coixins',
      accessories: 'Accessoris',
      store: 'Botiga',
      weekdays: 'Dl – Dv',
      weekend: 'Ds – Dg',
      closed: 'Tancat',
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
        altShowroom: 'Exposició de llits i matalassos a la botiga Fest Descans de Valls',
      },
      categories: {
        title: 'Les nostres categories',
        beds: { label: 'Bases i somiers', sub: 'Llits, canapès i somiers articulats' },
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
        altFacade: 'Façana de la botiga Fest Descans al Carrer Lluís Homs de Valls',
        altInterior: 'Interior de la botiga de matalassos Fest Descans',
        altExhibition: 'Exposició de matalassos per provar a Fest Descans',
      },
      about: {
        title: 'Botiga de matalassos a Valls',
        text1:
          "Fest Descans és una botiga especialitzada en descans a Valls (Alt Camp, Tarragona), oberta des de 1999. Venem matalassos viscoelàstics, de làtex natural i de molles ensacades, llits, canapès, somiers articulats, coixins i accessoris de descans.",
        text2:
          "A la botiga del Carrer Lluís Homs, 3 pots provar cada matalàs amb calma i t'ajudem a triar el que millor s'adapta a la teva manera de dormir, a la teva esquena i al teu pressupost. Després te'l portem a casa (entrega gratuïta a Valls, l'Alt Camp i zones properes), te'l muntem i ens emportem el matalàs vell.",
      },
      faq: {
        title: 'Preguntes freqüents',
      },
      brandStrip: {
        line1: "EL DESCANS ÉS L'EQUILIBRI",
        line2: 'DEL BENESTAR',
        address: 'Carrer Lluís Homs, 3 (Local 1G1) · 43800 Valls, Tarragona',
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
        weekend: 'Dissabte – Diumenge',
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
        nameTooShort: 'El nom ha de tenir com a mínim 2 caràcters.',
        messageHint: 'Mínim 10 caràcters.',
        messageTooShort: 'El missatge és massa curt: ha de tenir com a mínim 10 caràcters.',
        invalid: 'Reviseu les dades: el nom ha de tenir com a mínim 2 caràcters, el correu ha de ser vàlid i el missatge, d\'entre 10 i 2.000 caràcters.',
        captcha: "No hem pogut comprovar que no sou un robot. Espereu que es completi la verificació i torneu-ho a intentar.",
      },
      map: {
        iframeTitle: 'Ubicació de Fest Descans',
        openMaps: 'Obrir a Google Maps',
      },
    },
    products: {
      title: 'Catàleg',
      metaTitle: 'Catàleg de llits, matalassos i coixins',
      metaDescription:
        'Catàleg de Fest Descans a Valls: matalassos viscoelàstics, de làtex i de molles ensacades, llits, canapès, somiers articulats i coixins. Vine a provar-los a la botiga.',
      filters: {
        all: 'Tots',
        beds: 'Bases i somiers',
        mattresses: 'Matalassos',
        pillows: 'Coixins',
        accessories: 'Accessoris',
      },
      empty: 'No hi ha productes en aquesta categoria encara.',
    },
    product: {
      notFound: 'Producte no trobat',
      categories: {
        BED: 'Bases i somiers',
        MATTRESS: 'Matalàs',
        PILLOW: 'Coixí',
        ACCESSORY: 'Accessori',
      },
      featured: 'Destacat',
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
        'Centro Técnico de descanso en Valls, Tarragona. Camas, colchones y almohadas de calidad. Asesoramiento en tienda y entrega gratuita con montaje.',
    },
    notFound: {
      title: 'Página no encontrada',
      text: 'Esta página no existe o el producto ya no está en el catálogo.',
      cta: 'Ver el catálogo',
    },
    nav: {
      home: 'Fest Descans, inicio',
      catalog: 'Catálogo',
      contact: 'Contacto',
    },
    footer: {
      tagline: 'Centro Técnic del Descanso.',
      since: 'Especialistas en descanso desde 1999.',
      products: 'Productos',
      bedsAndCanapes: 'Bases y somieres',
      mattresses: 'Colchones',
      pillows: 'Almohadas',
      accessories: 'Accesorios',
      store: 'Tienda',
      weekdays: 'Lun – Vie',
      weekend: 'Sáb – Dom',
      closed: 'Cerrado',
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
        altShowroom: 'Exposición de camas y colchones en la tienda Fest Descans de Valls',
      },
      categories: {
        title: 'Nuestras categorías',
        beds: { label: 'Bases y somieres', sub: 'Camas, canapés y somieres articulados' },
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
        altFacade: 'Fachada de la tienda Fest Descans en el Carrer Lluís Homs de Valls',
        altInterior: 'Interior de la tienda de colchones Fest Descans',
        altExhibition: 'Exposición de colchones para probar en Fest Descans',
      },
      about: {
        title: 'Tienda de colchones en Valls',
        text1:
          'Fest Descans es una tienda especializada en descanso en Valls (Alt Camp, Tarragona), abierta desde 1999. Vendemos colchones viscoelásticos, de látex natural y de muelles ensacados, camas, canapés, somieres articulados, almohadas y accesorios de descanso.',
        text2:
          'En la tienda del Carrer Lluís Homs, 3 puedes probar cada colchón con calma y te ayudamos a elegir el que mejor se adapta a tu manera de dormir, a tu espalda y a tu presupuesto. Después te lo llevamos a casa (entrega gratuita en Valls, el Alt Camp y zonas cercanas), te lo montamos y nos llevamos el colchón viejo.',
      },
      faq: {
        title: 'Preguntas frecuentes',
      },
      brandStrip: {
        line1: "EL DESCANS ÉS L'EQUILIBRI",
        line2: 'DEL BENESTAR',
        address: 'Carrer Lluís Homs, 3 (Local 1G1) · 43800 Valls, Tarragona',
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
        weekend: 'Sábado – Domingo',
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
        nameTooShort: 'El nombre debe tener como mínimo 2 caracteres.',
        messageHint: 'Mínimo 10 caracteres.',
        messageTooShort: 'El mensaje es demasiado corto: debe tener como mínimo 10 caracteres.',
        invalid: 'Revisa los datos: el nombre debe tener como mínimo 2 caracteres, el email debe ser válido y el mensaje, de entre 10 y 2.000 caracteres.',
        captcha: 'No hemos podido comprobar que no eres un robot. Espera a que se complete la verificación e inténtalo de nuevo.',
      },
      map: {
        iframeTitle: 'Ubicación de Fest Descans',
        openMaps: 'Abrir en Google Maps',
      },
    },
    products: {
      title: 'Catálogo',
      metaTitle: 'Catálogo de camas, colchones y almohadas',
      metaDescription:
        'Catálogo de Fest Descans en Valls: colchones viscoelásticos, de látex y de muelles ensacados, camas, canapés, somieres articulados y almohadas. Ven a probarlos a la tienda.',
      filters: {
        all: 'Todos',
        beds: 'Bases y somieres',
        mattresses: 'Colchones',
        pillows: 'Almohadas',
        accessories: 'Accesorios',
      },
      empty: 'No hay productos en esta categoría todavía.',
    },
    product: {
      notFound: 'Producto no encontrado',
      categories: {
        BED: 'Bases y somieres',
        MATTRESS: 'Colchón',
        PILLOW: 'Almohada',
        ACCESSORY: 'Accesorio',
      },
      featured: 'Destacado',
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
