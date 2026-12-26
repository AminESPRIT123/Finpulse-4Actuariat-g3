/**
 * Chemins des API, tous servis par le Gateway (localhost:8087) via proxy.conf.json.
 * Un seul endroit à modifier si une route du Gateway change.
 */
export const API = {
  /** MS1 – route Gateway avec StripPrefix=1 */
  companies: '/entreprise/api/companies',
  /**
   * MS1 – partenaires. ATTENTION : le Gateway n'a pas encore de route pour /api/partners.
   * En attendant, proxy.conf.json envoie ce chemin directement à MS1 (port 8092).
   */
  partners: '/entreprise/api/partners',
  /** MS2 */
  invoices: '/api/invoices',
  /** MS3 */
  treasury: '/api/treasury/transactions',
  /** MS4 */
  riskAlerts: '/api/risks/alerts',
  /** MS5 (FastAPI : la barre finale évite une redirection 307) */
  notifications: '/api/notifications/',
} as const;
