import { Composition } from "remotion";
import { Trailer, TrailerProps } from "./Trailer";
import timeline from "./timeline.json";
import { Timeline } from "./types";

const data = timeline as Timeline;
const frames = data.clips.reduce((sum, clip) => sum + Math.round(clip.dur * data.fps), 0);

export const RemotionRoot: React.FC = () => {
	return (
		<>
			<Composition
				id="Trailer"
				component={Trailer}
				durationInFrames={frames}
				fps={data.fps}
				width={1920}
				height={1080}
				defaultProps={{ address: "Address in the description" } satisfies TrailerProps}
			/>
		</>
	);
};
