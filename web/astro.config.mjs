import { defineConfig } from 'astro/config';
import tailwindcss from '@tailwindcss/vite';

export default defineConfig({
  site: 'https://urara.rmc-8.com',
  i18n: {
    defaultLocale: 'en',
    locales: ['en', 'ja', 'de', 'es', 'fr', 'ko', 'pt'],
  },
  vite: {
    plugins: [tailwindcss()],
  },
});
