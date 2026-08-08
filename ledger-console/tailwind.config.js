/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        ink:          '#14171C',
        paper:        '#F7F5F0',
        'ledger-green': '#1F5E4C',
        'stamp-red':  '#B3432B',
        'gold-ink':   '#A67C3D',
        line:         '#D8D3C7',
      },
      fontFamily: {
        display: ['"Fraunces"', 'Georgia', 'serif'],
        mono:    ['"IBM Plex Mono"', '"Courier New"', 'monospace'],
        sans:    ['"Inter"', '"Source Sans Pro"', 'sans-serif'],
      },
    },
  },
  plugins: [],
}
