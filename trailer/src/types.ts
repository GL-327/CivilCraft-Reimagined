// One entry of src/timeline.json. Clips play back to back; music/score.py reads the same file for its hits.
export type Clip = {
	kind: "film" | "ui" | "black" | "title" | "end";
	// footage/<shot>.mp4 for film, ui/<shot>.png for ui.
	shot?: string;
	dur: number;
	// Seconds into the footage where the clip starts.
	trim?: number;
	rate?: number;
	// Scale at the start and the end of the clip, for a slow push.
	zoom?: [number, number];
	in?: "cut" | "flash" | "whip" | "glitch" | "fade" | "dip";
	grade?: "warm" | "cold" | "night" | "copy" | "end" | "neutral";
	// How broken the picture looks, 0 to 1.
	glitch?: number;
	dim?: number;
	label?: { kicker: string; text: string; icon?: string };
	copy?: { number: string; name: string; fidelity: number };
	lore?: string[];
	big?: string;
	// 0 none, 1 a tom, 2 a full impact, 3 the biggest.
	hit?: 0 | 1 | 2 | 3;
	section?: string;
	// Picked for the contact sheet.
	sheet?: boolean;
};

export type Timeline = {
	fps: number;
	bpm: number;
	clips: Clip[];
};
