import { loadFont as loadCinzel } from "@remotion/google-fonts/Cinzel";
import { loadFont as loadOswald } from "@remotion/google-fonts/Oswald";

export const serif = loadCinzel("normal", { weights: ["400", "700", "900"], subsets: ["latin"] }).fontFamily;
export const sans = loadOswald("normal", { weights: ["300", "500", "700"], subsets: ["latin"] }).fontFamily;
