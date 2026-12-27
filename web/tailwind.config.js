export default {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      colors: {
        cream: "#FBF6EE",
        sand: "#F3E8D8",
        espresso: "#2A1D18",
        spice: "#6B544A",
        crimson: "#A62C2B",
        turmeric: "#C98A1C",
        curry: "#2B6E3F",
      },
      fontFamily: {
        display: ['"Playfair Display"', "Georgia", "serif"],
        sans: ['"Plus Jakarta Sans"', "system-ui", "sans-serif"],
      },
    },
  },
  plugins: [],
};
