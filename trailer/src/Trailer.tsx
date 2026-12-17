import { AbsoluteFill, Sequence, staticFile } from "remotion";
import { Audio } from "@remotion/media";
import timeline from "./timeline.json";
import { Clip, Timeline } from "./types";
import { Footage } from "./parts/Footage";
import { UiPanel } from "./parts/UiPanel";
import { TitleCard } from "./parts/TitleCard";
import { EndCard } from "./parts/EndCard";
import { Grain, Letterbox, Transition } from "./parts/Effects";
import { BigWord, CopyCard, Label, Lore } from "./parts/Overlays";

export type TrailerProps = {
	address: string;
};

const data = timeline as Timeline;

const Picture: React.FC<{ clip: Clip; index: number; frames: number; address: string }> = ({ clip, index, frames, address }) => {
	switch (clip.kind) {
		case "film":
			return <Footage clip={clip} index={index} frames={frames} />;
		case "ui":
			return <UiPanel clip={clip} frames={frames} />;
		case "title":
			return <TitleCard clip={clip} index={index} frames={frames} />;
		case "end":
			return <EndCard clip={clip} index={index} frames={frames} address={address} />;
		default:
			return null;
	}
};

export const Trailer: React.FC<TrailerProps> = ({ address }) => {
	let start = 0;
	const clips = data.clips.map((clip, index) => {
		const frames = Math.round(clip.dur * data.fps);
		const from = start;
		start += frames;
		return (
			<Sequence key={index} name={`${index} ${clip.shot ?? clip.kind}`} from={from} durationInFrames={frames}>
				<AbsoluteFill style={{ backgroundColor: "black" }}>
					<Picture clip={clip} index={index} frames={frames} address={address} />
					{clip.kind !== "end" && clip.kind !== "title" ? <Letterbox /> : null}
					{clip.lore ? <Lore lines={clip.lore} frames={frames} /> : null}
					{clip.big ? <BigWord text={clip.big} frames={frames} /> : null}
					{clip.label ? <Label kicker={clip.label.kicker} text={clip.label.text} icon={clip.label.icon} frames={frames} /> : null}
					{clip.copy ? <CopyCard {...clip.copy} frames={frames} /> : null}
					<Transition kind={clip.in ?? "cut"} />
				</AbsoluteFill>
			</Sequence>
		);
	});
	return (
		<AbsoluteFill style={{ backgroundColor: "black" }}>
			{clips}
			<Grain />
			<Audio src={staticFile("audio/score.wav")} />
		</AbsoluteFill>
	);
};
