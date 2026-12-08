package com.civilcraft.world.tunnel;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/** The passes that make a scan worse. One call to {@link #pass} is one step, and every number grows with the depth. */
final class Degrade {
	/** Cell width in blocks. */
	private static final int[] CELL = {0, 2, 3, 4, 5};
	/** Chance that a column spreads its surface onto a neighbour, and how many cells down it reaches. */
	private static final double[] BLEED = {0, 0.12, 0.22, 0.32, 0.45};
	private static final int[] BLEED_REACH = {0, 3, 4, 6, 8};
	private static final double[] DROPOUT = {0, 0.02, 0.04, 0.07, 0.10};
	/** Share of the solid cells that get copied again somewhere above. */
	private static final double[] FLOATERS = {0, 0.004, 0.008, 0.015, 0.025};
	/** Sideways slide in blocks at the top of the box. */
	private static final int[] DRIFT = {0, 1, 2, 3, 4};
	private static final int DRIFT_PERIOD = 12;
	/** A block with air above it counts this many times in a vote, so a lawn stays grass instead of turning into the dirt under it. */
	private static final int SURFACE_WEIGHT = 3;

	private Degrade() {
	}

	static Scan pass(Scan in, int depth, long seed) {
		if (depth < 1 || depth > 4) {
			throw new IllegalArgumentException("Depth must be 1 to 4, not " + depth);
		}
		SplittableRandom random = new SplittableRandom(seed * 31 + depth);
		Scan out = new Scan(in.sx, in.sy, in.sz, in.minY, in.centreX, in.centreY, in.centreZ, props(in.props, random));
		int[] map = new int[in.palette.size()];
		for (int i = 0; i < map.length; i++) {
			map[i] = out.paletteIndex(Palette.at(in.palette.get(i), depth));
		}
		int water = out.palette.indexOf(Palette.WATER);

		int c = CELL[depth];
		int nx = Math.max(1, in.sx / c);
		int ny = Math.max(1, in.sy / c);
		int nz = Math.max(1, in.sz / c);
		int[] grid = vote(in, map, out.palette.size(), c, nx, ny, nz);
		paintSurface(in, map, grid, out.palette.size(), water, c, nx, ny, nz);
		bleed(grid, nx, ny, nz, water, BLEED[depth], BLEED_REACH[depth], random);
		dropout(grid, DROPOUT[depth], random);
		floaters(grid, nx, ny, nz, water, FLOATERS[depth], depth, random);

		for (int y = 0; y < in.sy; y++) {
			for (int z = 0; z < in.sz; z++) {
				for (int x = 0; x < in.sx; x++) {
					out.cells[out.at(x, y, z)] = grid[(Math.min(y / c, ny - 1) * nz + Math.min(z / c, nz - 1)) * nx + Math.min(x / c, nx - 1)];
				}
			}
		}
		echo(out, depth, c, random);
		drift(out, depth, random);
		return out;
	}

	/** Each cell becomes its most common block, or air if air fills half of it or more. The last cell on an axis takes the remainder. */
	private static int[] vote(Scan in, int[] map, int kinds, int c, int nx, int ny, int nz) {
		int[] grid = new int[nx * ny * nz];
		int[] counts = new int[kinds];
		for (int cy = 0; cy < ny; cy++) {
			for (int cz = 0; cz < nz; cz++) {
				for (int cx = 0; cx < nx; cx++) {
					int total = 0;
					int air = 0;
					for (int y = cy * c; y < (cy == ny - 1 ? in.sy : cy * c + c); y++) {
						for (int z = cz * c; z < (cz == nz - 1 ? in.sz : cz * c + c); z++) {
							for (int x = cx * c; x < (cx == nx - 1 ? in.sx : cx * c + c); x++) {
								int kind = map[in.cells[in.at(x, y, z)]];
								if (kind == 0) {
									air++;
								} else {
									counts[kind] += y + 1 >= in.sy || map[in.cells[in.at(x, y + 1, z)]] == 0 ? SURFACE_WEIGHT : 1;
								}
								total++;
							}
						}
					}
					int best = 0;
					int bestCount = 0;
					for (int k = 1; k < kinds; k++) {
						if (counts[k] > bestCount) {
							best = k;
							bestCount = counts[k];
						}
					}
					grid[(cy * nz + cz) * nx + cx] = air * 2 >= total ? 0 : best;
					java.util.Arrays.fill(counts, 0);
				}
			}
		}
		return grid;
	}

	/** The top cell of each column takes the most common block that was on top of the ground there, so hills stay green however coarse the cells are. */
	private static void paintSurface(Scan in, int[] map, int[] grid, int kinds, int water, int c, int nx, int ny, int nz) {
		int[] counts = new int[kinds];
		for (int cz = 0; cz < nz; cz++) {
			for (int cx = 0; cx < nx; cx++) {
				for (int z = cz * c; z < (cz == nz - 1 ? in.sz : cz * c + c); z++) {
					for (int x = cx * c; x < (cx == nx - 1 ? in.sx : cx * c + c); x++) {
						for (int y = in.sy - 1; y >= 0; y--) {
							int kind = map[in.cells[in.at(x, y, z)]];
							if (kind != 0) {
								counts[kind]++;
								break;
							}
						}
					}
				}
				int best = 0;
				for (int k = 1; k < kinds; k++) {
					if (counts[k] > counts[best]) {
						best = k;
					}
				}
				java.util.Arrays.fill(counts, 0);
				int top = ny - 1;
				while (top >= 0 && grid[(top * nz + cz) * nx + cx] == 0) {
					top--;
				}
				if (top >= 0 && best != 0 && best != water && grid[(top * nz + cz) * nx + cx] != water) {
					grid[(top * nz + cz) * nx + cx] = best;
				}
			}
		}
	}

	/** The top of a column spreads onto a neighbouring column, so a tree can come out as a pillar of grass. */
	private static void bleed(int[] grid, int nx, int ny, int nz, int water, double chance, int reach, SplittableRandom random) {
		int[] top = new int[nx * nz];
		for (int cz = 0; cz < nz; cz++) {
			for (int cx = 0; cx < nx; cx++) {
				int t = ny - 1;
				while (t >= 0 && grid[(t * nz + cz) * nx + cx] == 0) {
					t--;
				}
				top[cz * nx + cx] = t;
			}
		}
		int[] source = grid.clone();
		int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
		for (int cz = 0; cz < nz; cz++) {
			for (int cx = 0; cx < nx; cx++) {
				int t = top[cz * nx + cx];
				int material = t < 0 ? 0 : source[(t * nz + cz) * nx + cx];
				if (material == 0 || material == water || random.nextDouble() >= chance) {
					continue;
				}
				int[] step = steps[random.nextInt(4)];
				int ox = cx + step[0];
				int oz = cz + step[1];
				if (ox < 0 || oz < 0 || ox >= nx || oz >= nz) {
					continue;
				}
				for (int y = top[oz * nx + ox], n = 0; y >= 0 && n < reach; y--, n++) {
					int cell = (y * nz + oz) * nx + ox;
					if (grid[cell] == 0 || grid[cell] == water) {
						break;
					}
					grid[cell] = material;
				}
			}
		}
	}

	private static void dropout(int[] grid, double chance, SplittableRandom random) {
		for (int i = 0; i < grid.length; i++) {
			if (grid[i] != 0 && random.nextDouble() < chance) {
				grid[i] = 0;
			}
		}
	}

	/** A few cells are copied again into the air a short way above. */
	private static void floaters(int[] grid, int nx, int ny, int nz, int water, double share, int depth, SplittableRandom random) {
		int solid = 0;
		for (int cell : grid) {
			if (cell != 0) {
				solid++;
			}
		}
		int wanted = (int) Math.round(solid * share);
		for (int i = 0; i < wanted; i++) {
			for (int tries = 0; tries < 20; tries++) {
				int from = random.nextInt(grid.length);
				if (grid[from] == 0 || grid[from] == water) {
					continue;
				}
				int to = from + (2 + random.nextInt(2 + depth)) * nz * nx;
				if (to < grid.length && grid[to] == 0) {
					grid[to] = grid[from];
				}
				break;
			}
		}
	}

	/** Each horizontal slice slides by a slow noise, more at the top, so tall things lean. */
	private static void drift(Scan scan, int depth, SplittableRandom random) {
		int knots = scan.sy / DRIFT_PERIOD + 2;
		double[] noiseX = new double[knots];
		double[] noiseZ = new double[knots];
		for (int i = 0; i < knots; i++) {
			noiseX[i] = random.nextDouble() * 2 - 1;
			noiseZ[i] = random.nextDouble() * 2 - 1;
		}
		int[] layer = new int[scan.sx * scan.sz];
		for (int y = 0; y < scan.sy; y++) {
			double t = (double) y / DRIFT_PERIOD;
			int knot = (int) t;
			double f = t - knot;
			f = f * f * (3 - 2 * f);
			double reach = DRIFT[depth] * (0.25 + 0.75 * y / scan.sy);
			int dx = (int) Math.round(reach * (noiseX[knot] * (1 - f) + noiseX[knot + 1] * f));
			int dz = (int) Math.round(reach * (noiseZ[knot] * (1 - f) + noiseZ[knot + 1] * f));
			if (dx == 0 && dz == 0) {
				continue;
			}
			System.arraycopy(scan.cells, scan.at(0, y, 0), layer, 0, layer.length);
			for (int z = 0; z < scan.sz; z++) {
				for (int x = 0; x < scan.sx; x++) {
					int fromX = Math.max(0, Math.min(scan.sx - 1, x - dx));
					int fromZ = Math.max(0, Math.min(scan.sz - 1, z - dz));
					scan.cells[scan.at(x, y, z)] = layer[fromZ * scan.sx + fromX];
				}
			}
		}
	}

	/** One sub-box is repeated nearby over what is already there. At depth 3 only its solid cells land; at depth 4 its air does too. */
	private static void echo(Scan scan, int depth, int c, SplittableRandom random) {
		if (depth < 3) {
			return;
		}
		for (int echoes = depth - 2; echoes > 0; echoes--) {
			int w = Math.max(c, scan.sx / 5 / c * c + random.nextInt(scan.sx / 6 / c + 1) * c);
			int d = Math.max(c, scan.sz / 5 / c * c + random.nextInt(scan.sz / 6 / c + 1) * c);
			int h = Math.max(c, Math.min(scan.sy / c * c, scan.sy / 3 / c * c + random.nextInt(scan.sy / 4 / c + 1) * c));
			int bestX = 0;
			int bestY = 0;
			int bestZ = 0;
			int bestSolid = -1;
			for (int tries = 0; tries < 8; tries++) {
				int x0 = random.nextInt(Math.max(1, (scan.sx - w) / c)) * c;
				int y0 = random.nextInt(Math.max(1, (scan.sy - h) / c)) * c;
				int z0 = random.nextInt(Math.max(1, (scan.sz - d) / c)) * c;
				int solid = 0;
				for (int y = y0; y < y0 + h; y += 2) {
					for (int z = z0; z < z0 + d; z += 2) {
						for (int x = x0; x < x0 + w; x += 2) {
							if (!scan.isAir(x, y, z)) {
								solid++;
							}
						}
					}
				}
				if (solid > bestSolid) {
					bestSolid = solid;
					bestX = x0;
					bestY = y0;
					bestZ = z0;
				}
			}
			int moveX = (random.nextBoolean() ? 1 : -1) * (w / 2 / c + random.nextInt(w / 2 / c + 1)) * c;
			int moveZ = (random.nextInt(d / c + 1) - d / 2 / c) * c;
			int moveY = (random.nextInt(3) - 1) * c;
			int[] before = scan.cells.clone();
			for (int y = 0; y < h; y++) {
				for (int z = 0; z < d; z++) {
					for (int x = 0; x < w; x++) {
						int value = before[scan.at(bestX + x, bestY + y, bestZ + z)];
						int tx = bestX + x + moveX;
						int ty = bestY + y + moveY;
						int tz = bestZ + z + moveZ;
						if ((value != 0 || depth == 4) && scan.inside(tx, ty, tz)) {
							scan.cells[scan.at(tx, ty, tz)] = value;
						}
					}
				}
			}
		}
	}

	/** Station labels lose their order a little more at every step: Banker, Bankre, Abknre. */
	private static List<Scan.Prop> props(List<Scan.Prop> in, SplittableRandom random) {
		List<Scan.Prop> out = new ArrayList<>(in.size());
		for (Scan.Prop prop : in) {
			out.add(new Scan.Prop(prop.x(), prop.y(), prop.z(), shuffle(prop.label(), random), prop.block(), prop.profession(), prop.yaw()));
		}
		return out;
	}

	static String shuffle(String label, SplittableRandom random) {
		char[] letters = label.toCharArray();
		for (int swaps = 1 + letters.length / 8; swaps > 0; swaps--) {
			for (int tries = 0; tries < 12; tries++) {
				int i = random.nextInt(Math.max(1, letters.length - 1));
				if (i + 1 < letters.length && Character.isLetter(letters[i]) && Character.isLetter(letters[i + 1]) && letters[i] != letters[i + 1]) {
					char swapped = letters[i];
					letters[i] = letters[i + 1];
					letters[i + 1] = swapped;
					break;
				}
			}
		}
		return new String(letters);
	}
}
