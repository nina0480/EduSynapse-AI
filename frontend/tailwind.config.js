/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        navy: { DEFAULT: '#111827', surface: '#182033', raised: '#1E293B', line: '#2A3650' },
        violet: { DEFAULT: '#7C3AED', soft: '#8B5CF6' },
        cyan: { DEFAULT: '#06B6D4' },
        ink: { DEFAULT: '#F8FAFC', muted: '#94A3B8' },
      },
      fontFamily: { sans: ['Inter', 'ui-sans-serif', 'system-ui', 'Segoe UI', 'Roboto', 'sans-serif'] },
      boxShadow: { glow: '0 0 0 1px rgba(124,58,237,.35), 0 8px 30px -8px rgba(124,58,237,.35)' },
    },
  },
  plugins: [],
};
