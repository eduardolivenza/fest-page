/** The shop's fixed facts: shown on the contact page and published to search engines (structured data, llms.txt). */
export const STORE = {
  name: 'Fest Descans',
  legalTagline: 'Centre Tècnic del Descans',
  foundingYear: 1999,
  street: 'Carrer Lluís Homs, 3',
  postalCode: '43800',
  locality: 'Valls',
  region: 'Tarragona',
  country: 'ES',
  /** Shown as one line on the contact page. */
  city: '43800 Valls, Tarragona',
  phone: '+34 977 608 088',
  email: 'info@fest.cat',
  /** Where the map pin of the Google Maps embed is. */
  geo: { latitude: 41.2867953, longitude: 1.2581613 },
  mapsEmbed:
    'https://www.google.com/maps/embed?pb=!1m18!1m12!1m3!1d1508.7!2d1.2581613!3d41.2867953!2m3!1f0!2f0!3f0!3m2!1i1024!2i768!4f13.1!3m3!1m2!1s0x12a4008e538c5fcb%3A0x76b3e9379db77652!2sFest+Descans!5e0!3m2!1ses!2ses!4v1',
  mapsUrl: 'https://maps.app.goo.gl/b5ztEJ13dGMU3Ge7A',
  /** The Google Business Profile. */
  googleBusinessUrl: 'https://share.google/7ehKKSOd5XuNttQM0',
  /** Opening hours, 24 h: weekdays (split shift) and Saturday morning; closed on Sunday. */
  hours: {
    weekdays: [
      ['10:00', '14:00'],
      ['16:30', '20:00'],
    ],
    saturday: [['10:00', '14:00']],
  },
} as const;
