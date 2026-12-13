/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './web/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        obsidian: '#08080A',
        carbon: '#111115',
        graphite: '#191920',
        hairline: '#25252E',
        volt: '#D4FF2A',
        swissBg: '#F6F6F4',
        swissBorder: '#E4E4E9',
        studioRed: '#FF4557',
        studioGreen: '#22C55E'
      },
      fontFamily: {
        display: ['"Space Grotesk"', 'system-ui', 'sans-serif'],
        sans: ['Inter', 'system-ui', 'sans-serif'],
        mono: ['"JetBrains Mono"', 'monospace']
      }
    }
  },
  plugins: []
};
