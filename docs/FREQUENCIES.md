# Material frequencies

Every block in the pool has the same weight, so each one has the same chance of being chosen for a chunk.
The numbers below come from `FrequencyReportTest`, which asks the same `ChunkPlan` that production uses
(no chunk is generated) over the real pools dumped from running servers (`/randomchunks catalog`).
Raw counts for every block are in `core/build/frequencies-VERSION.tsv` after the test has run;
the per-block table is reproduced at the end of each section.

## Minecraft 1.20.1

```
version 1.20.1: 312 materials, 1600000 chunk selections over 10 seeds
expected per material 0.3205%
chi-square 328.8 for 311 degrees of freedom (z 0.72)
largest single-material deviation 2.74 standard deviations
moved by adjacency 4478 (0.2799%)
minecraft:tnt                drawn 0.3159% final 0.2819%
minecraft:water              drawn 0.3160% final 0.3091%
minecraft:lava               drawn 0.3148% final 0.3034%
minecraft:air                drawn 0.3108% final 0.3034%
minecraft:diamond_block      drawn 0.3279% final 0.3286%
minecraft:ancient_debris     drawn 0.3236% final 0.3241%
minecraft:stone              drawn 0.3234% final 0.3244%
minecraft:oak_planks         drawn 0.3273% final 0.3284%
```

Before the safety rules (the draw) and after them (the final chunk material), each over 1,600,000 chunk selections:

| material | expected | drawn | after safety rules |
|---|---|---|---|
| minecraft:tnt | 0.3205% | 0.3159% | 0.2819% |
| minecraft:water | 0.3205% | 0.3160% | 0.3091% |
| minecraft:lava | 0.3205% | 0.3147% | 0.3034% |
| minecraft:air | 0.3205% | 0.3108% | 0.3034% |
| minecraft:diamond_block | 0.3205% | 0.3279% | 0.3286% |
| minecraft:ancient_debris | 0.3205% | 0.3236% | 0.3241% |
| minecraft:stone | 0.3205% | 0.3234% | 0.3244% |
| minecraft:oak_planks | 0.3205% | 0.3273% | 0.3284% |
| minecraft:cobblestone | 0.3205% | 0.3161% | 0.3170% |
| minecraft:white_wool | 0.3205% | 0.3186% | 0.3198% |

Every one of the 312 blocks is drawn with 0.3205%.

Final share by category (this is only the number of blocks in the category, not a weight):

| category | blocks | final share |
|---|---|---|
| building | 58 | 18.65% |
| common | 45 | 14.47% |
| decorative | 146 | 46.97% |
| functional | 18 | 5.75% |
| hazardous | 3 | 0.96% |
| infested | 7 | 2.02% |
| lava | 1 | 0.30% |
| tnt | 1 | 0.28% |
| valuable | 31 | 9.98% |
| void | 1 | 0.30% |
| water | 1 | 0.31% |

<details><summary>Every block: expected, drawn, deviation, final</summary>

| block | category | expected | drawn | z | final |
|---|---|---|---|---|---|
| minecraft:acacia_leaves | decorative | 5128.2 | 5189 | +0.85 | 5202 |
| minecraft:acacia_log | decorative | 5128.2 | 5188 | +0.84 | 5206 |
| minecraft:acacia_planks | decorative | 5128.2 | 5085 | -0.60 | 5097 |
| minecraft:acacia_wood | decorative | 5128.2 | 5089 | -0.55 | 5112 |
| minecraft:air | void | 5128.2 | 4973 | -2.17 | 4855 |
| minecraft:amethyst_block | decorative | 5128.2 | 5100 | -0.39 | 5115 |
| minecraft:ancient_debris | valuable | 5128.2 | 5177 | +0.68 | 5185 |
| minecraft:andesite | common | 5128.2 | 5214 | +1.20 | 5234 |
| minecraft:azalea_leaves | decorative | 5128.2 | 4994 | -1.88 | 5015 |
| minecraft:bamboo_block | decorative | 5128.2 | 5122 | -0.09 | 5142 |
| minecraft:bamboo_mosaic | decorative | 5128.2 | 5119 | -0.13 | 5135 |
| minecraft:bamboo_planks | decorative | 5128.2 | 5187 | +0.82 | 5205 |
| minecraft:basalt | common | 5128.2 | 5148 | +0.28 | 5158 |
| minecraft:birch_leaves | decorative | 5128.2 | 5025 | -1.44 | 5040 |
| minecraft:birch_log | decorative | 5128.2 | 5166 | +0.53 | 5181 |
| minecraft:birch_planks | decorative | 5128.2 | 5109 | -0.27 | 5132 |
| minecraft:birch_wood | decorative | 5128.2 | 5200 | +1.00 | 5217 |
| minecraft:black_concrete | building | 5128.2 | 5081 | -0.66 | 5092 |
| minecraft:black_glazed_terracotta | decorative | 5128.2 | 5181 | +0.74 | 5194 |
| minecraft:black_stained_glass | decorative | 5128.2 | 5135 | +0.10 | 5155 |
| minecraft:black_terracotta | common | 5128.2 | 5097 | -0.44 | 5105 |
| minecraft:black_wool | decorative | 5128.2 | 5145 | +0.23 | 5157 |
| minecraft:blackstone | common | 5128.2 | 5206 | +1.09 | 5224 |
| minecraft:blue_concrete | building | 5128.2 | 5214 | +1.20 | 5227 |
| minecraft:blue_glazed_terracotta | decorative | 5128.2 | 5051 | -1.08 | 5068 |
| minecraft:blue_ice | common | 5128.2 | 5038 | -1.26 | 5052 |
| minecraft:blue_stained_glass | decorative | 5128.2 | 5008 | -1.68 | 5025 |
| minecraft:blue_terracotta | common | 5128.2 | 5062 | -0.93 | 5077 |
| minecraft:blue_wool | decorative | 5128.2 | 5169 | +0.57 | 5177 |
| minecraft:bone_block | functional | 5128.2 | 5069 | -0.83 | 5087 |
| minecraft:bookshelf | functional | 5128.2 | 5229 | +1.41 | 5243 |
| minecraft:bricks | building | 5128.2 | 5168 | +0.56 | 5192 |
| minecraft:brown_concrete | building | 5128.2 | 5324 | +2.74 | 5340 |
| minecraft:brown_glazed_terracotta | decorative | 5128.2 | 5151 | +0.32 | 5163 |
| minecraft:brown_mushroom_block | decorative | 5128.2 | 5181 | +0.74 | 5193 |
| minecraft:brown_stained_glass | decorative | 5128.2 | 5215 | +1.21 | 5230 |
| minecraft:brown_terracotta | common | 5128.2 | 5200 | +1.00 | 5215 |
| minecraft:brown_wool | decorative | 5128.2 | 5171 | +0.60 | 5186 |
| minecraft:budding_amethyst | decorative | 5128.2 | 5173 | +0.63 | 5186 |
| minecraft:calcite | common | 5128.2 | 5201 | +1.02 | 5214 |
| minecraft:carved_pumpkin | functional | 5128.2 | 5075 | -0.74 | 5091 |
| minecraft:cherry_leaves | decorative | 5128.2 | 5007 | -1.70 | 5027 |
| minecraft:cherry_log | decorative | 5128.2 | 5073 | -0.77 | 5089 |
| minecraft:cherry_planks | decorative | 5128.2 | 5128 | -0.00 | 5144 |
| minecraft:cherry_wood | decorative | 5128.2 | 5173 | +0.63 | 5185 |
| minecraft:chiseled_deepslate | building | 5128.2 | 5053 | -1.05 | 5059 |
| minecraft:chiseled_nether_bricks | building | 5128.2 | 5054 | -1.04 | 5071 |
| minecraft:chiseled_polished_blackstone | building | 5128.2 | 5008 | -1.68 | 5026 |
| minecraft:chiseled_quartz_block | building | 5128.2 | 5250 | +1.70 | 5279 |
| minecraft:chiseled_red_sandstone | building | 5128.2 | 5116 | -0.17 | 5133 |
| minecraft:chiseled_sandstone | building | 5128.2 | 5179 | +0.71 | 5191 |
| minecraft:chiseled_stone_bricks | building | 5128.2 | 5035 | -1.30 | 5046 |
| minecraft:clay | common | 5128.2 | 5162 | +0.47 | 5173 |
| minecraft:coal_block | valuable | 5128.2 | 5144 | +0.22 | 5154 |
| minecraft:coal_ore | valuable | 5128.2 | 5208 | +1.12 | 5220 |
| minecraft:coarse_dirt | common | 5128.2 | 5016 | -1.57 | 5033 |
| minecraft:cobbled_deepslate | decorative | 5128.2 | 5274 | +2.04 | 5296 |
| minecraft:cobblestone | building | 5128.2 | 5058 | -0.98 | 5072 |
| minecraft:cobweb | hazardous | 5128.2 | 5115 | -0.18 | 5115 |
| minecraft:copper_ore | valuable | 5128.2 | 5031 | -1.36 | 5048 |
| minecraft:cracked_deepslate_bricks | building | 5128.2 | 5172 | +0.61 | 5184 |
| minecraft:cracked_deepslate_tiles | decorative | 5128.2 | 4962 | -2.32 | 4973 |
| minecraft:cracked_nether_bricks | building | 5128.2 | 5124 | -0.06 | 5137 |
| minecraft:cracked_polished_blackstone_bricks | building | 5128.2 | 5119 | -0.13 | 5129 |
| minecraft:cracked_stone_bricks | building | 5128.2 | 5116 | -0.17 | 5132 |
| minecraft:crafting_table | functional | 5128.2 | 5044 | -1.18 | 5059 |
| minecraft:crimson_hyphae | decorative | 5128.2 | 4980 | -2.07 | 4994 |
| minecraft:crimson_planks | decorative | 5128.2 | 5080 | -0.67 | 5094 |
| minecraft:crimson_stem | decorative | 5128.2 | 5073 | -0.77 | 5086 |
| minecraft:crying_obsidian | decorative | 5128.2 | 5281 | +2.14 | 5293 |
| minecraft:cut_red_sandstone | building | 5128.2 | 5276 | +2.07 | 5284 |
| minecraft:cut_sandstone | building | 5128.2 | 5019 | -1.53 | 5037 |
| minecraft:cyan_concrete | building | 5128.2 | 5095 | -0.46 | 5116 |
| minecraft:cyan_glazed_terracotta | decorative | 5128.2 | 5136 | +0.11 | 5149 |
| minecraft:cyan_stained_glass | decorative | 5128.2 | 5122 | -0.09 | 5135 |
| minecraft:cyan_terracotta | common | 5128.2 | 5108 | -0.28 | 5124 |
| minecraft:cyan_wool | decorative | 5128.2 | 5074 | -0.76 | 5093 |
| minecraft:dark_oak_leaves | decorative | 5128.2 | 5084 | -0.62 | 5096 |
| minecraft:dark_oak_log | decorative | 5128.2 | 5162 | +0.47 | 5175 |
| minecraft:dark_oak_planks | decorative | 5128.2 | 5185 | +0.79 | 5200 |
| minecraft:dark_oak_wood | decorative | 5128.2 | 5174 | +0.64 | 5187 |
| minecraft:dark_prismarine | building | 5128.2 | 5266 | +1.93 | 5287 |
| minecraft:dead_brain_coral_block | decorative | 5128.2 | 5092 | -0.51 | 5101 |
| minecraft:dead_bubble_coral_block | decorative | 5128.2 | 5113 | -0.21 | 5131 |
| minecraft:dead_fire_coral_block | decorative | 5128.2 | 5001 | -1.78 | 5011 |
| minecraft:dead_horn_coral_block | decorative | 5128.2 | 5167 | +0.54 | 5181 |
| minecraft:dead_tube_coral_block | decorative | 5128.2 | 5189 | +0.85 | 5203 |
| minecraft:deepslate | common | 5128.2 | 5156 | +0.39 | 5166 |
| minecraft:deepslate_bricks | building | 5128.2 | 5110 | -0.25 | 5125 |
| minecraft:deepslate_coal_ore | valuable | 5128.2 | 5169 | +0.57 | 5182 |
| minecraft:deepslate_copper_ore | valuable | 5128.2 | 5058 | -0.98 | 5073 |
| minecraft:deepslate_diamond_ore | valuable | 5128.2 | 5210 | +1.14 | 5232 |
| minecraft:deepslate_emerald_ore | valuable | 5128.2 | 5030 | -1.37 | 5048 |
| minecraft:deepslate_gold_ore | valuable | 5128.2 | 5102 | -0.37 | 5117 |
| minecraft:deepslate_iron_ore | valuable | 5128.2 | 5153 | +0.35 | 5165 |
| minecraft:deepslate_lapis_ore | valuable | 5128.2 | 5199 | +0.99 | 5213 |
| minecraft:deepslate_redstone_ore | valuable | 5128.2 | 5058 | -0.98 | 5075 |
| minecraft:deepslate_tiles | decorative | 5128.2 | 5210 | +1.14 | 5220 |
| minecraft:diamond_block | valuable | 5128.2 | 5246 | +1.65 | 5257 |
| minecraft:diamond_ore | valuable | 5128.2 | 5228 | +1.40 | 5244 |
| minecraft:diorite | common | 5128.2 | 5078 | -0.70 | 5088 |
| minecraft:dirt | common | 5128.2 | 5244 | +1.62 | 5260 |
| minecraft:dried_kelp_block | functional | 5128.2 | 5020 | -1.51 | 5032 |
| minecraft:dripstone_block | common | 5128.2 | 5099 | -0.41 | 5115 |
| minecraft:emerald_block | valuable | 5128.2 | 5127 | -0.02 | 5142 |
| minecraft:emerald_ore | valuable | 5128.2 | 5033 | -1.33 | 5047 |
| minecraft:end_stone | common | 5128.2 | 5157 | +0.40 | 5171 |
| minecraft:end_stone_bricks | building | 5128.2 | 5091 | -0.52 | 5107 |
| minecraft:flowering_azalea_leaves | decorative | 5128.2 | 5137 | +0.12 | 5147 |
| minecraft:gilded_blackstone | valuable | 5128.2 | 5096 | -0.45 | 5109 |
| minecraft:glass | decorative | 5128.2 | 5072 | -0.79 | 5081 |
| minecraft:glowstone | functional | 5128.2 | 5201 | +1.02 | 5215 |
| minecraft:gold_block | valuable | 5128.2 | 5237 | +1.52 | 5258 |
| minecraft:gold_ore | valuable | 5128.2 | 5082 | -0.65 | 5090 |
| minecraft:granite | common | 5128.2 | 5132 | +0.05 | 5147 |
| minecraft:gray_concrete | building | 5128.2 | 5213 | +1.19 | 5230 |
| minecraft:gray_glazed_terracotta | decorative | 5128.2 | 5131 | +0.04 | 5144 |
| minecraft:gray_stained_glass | decorative | 5128.2 | 5230 | +1.42 | 5246 |
| minecraft:gray_terracotta | common | 5128.2 | 5209 | +1.13 | 5218 |
| minecraft:gray_wool | decorative | 5128.2 | 5161 | +0.46 | 5179 |
| minecraft:green_concrete | building | 5128.2 | 5038 | -1.26 | 5057 |
| minecraft:green_glazed_terracotta | decorative | 5128.2 | 5043 | -1.19 | 5056 |
| minecraft:green_stained_glass | decorative | 5128.2 | 4994 | -1.88 | 5002 |
| minecraft:green_terracotta | common | 5128.2 | 5086 | -0.59 | 5107 |
| minecraft:green_wool | decorative | 5128.2 | 5246 | +1.65 | 5262 |
| minecraft:hay_block | functional | 5128.2 | 5108 | -0.28 | 5119 |
| minecraft:honey_block | functional | 5128.2 | 5004 | -1.74 | 5025 |
| minecraft:honeycomb_block | decorative | 5128.2 | 5112 | -0.23 | 5126 |
| minecraft:infested_chiseled_stone_bricks | infested | 5128.2 | 5129 | +0.01 | 4626 |
| minecraft:infested_cobblestone | infested | 5128.2 | 5114 | -0.20 | 4623 |
| minecraft:infested_cracked_stone_bricks | infested | 5128.2 | 5140 | +0.16 | 4613 |
| minecraft:infested_deepslate | infested | 5128.2 | 5148 | +0.28 | 4631 |
| minecraft:infested_mossy_stone_bricks | infested | 5128.2 | 5075 | -0.74 | 4593 |
| minecraft:infested_stone | infested | 5128.2 | 5056 | -1.01 | 4574 |
| minecraft:infested_stone_bricks | infested | 5128.2 | 5262 | +1.87 | 4738 |
| minecraft:iron_block | valuable | 5128.2 | 5183 | +0.77 | 5192 |
| minecraft:iron_ore | valuable | 5128.2 | 5266 | +1.93 | 5282 |
| minecraft:jack_o_lantern | functional | 5128.2 | 5076 | -0.73 | 5088 |
| minecraft:jungle_leaves | decorative | 5128.2 | 5221 | +1.30 | 5233 |
| minecraft:jungle_log | decorative | 5128.2 | 5250 | +1.70 | 5276 |
| minecraft:jungle_planks | decorative | 5128.2 | 5110 | -0.25 | 5131 |
| minecraft:jungle_wood | decorative | 5128.2 | 5217 | +1.24 | 5231 |
| minecraft:lapis_block | valuable | 5128.2 | 5132 | +0.05 | 5144 |
| minecraft:lapis_ore | valuable | 5128.2 | 5151 | +0.32 | 5164 |
| minecraft:lava | lava | 5128.2 | 5036 | -1.29 | 4855 |
| minecraft:light_blue_concrete | building | 5128.2 | 5267 | +1.94 | 5285 |
| minecraft:light_blue_glazed_terracotta | decorative | 5128.2 | 5103 | -0.35 | 5118 |
| minecraft:light_blue_stained_glass | decorative | 5128.2 | 5104 | -0.34 | 5126 |
| minecraft:light_blue_terracotta | common | 5128.2 | 5174 | +0.64 | 5191 |
| minecraft:light_blue_wool | decorative | 5128.2 | 5196 | +0.95 | 5216 |
| minecraft:light_gray_concrete | building | 5128.2 | 5055 | -1.02 | 5069 |
| minecraft:light_gray_glazed_terracotta | decorative | 5128.2 | 5313 | +2.58 | 5327 |
| minecraft:light_gray_stained_glass | decorative | 5128.2 | 5232 | +1.45 | 5245 |
| minecraft:light_gray_terracotta | common | 5128.2 | 5194 | +0.92 | 5215 |
| minecraft:light_gray_wool | decorative | 5128.2 | 4981 | -2.06 | 4995 |
| minecraft:lime_concrete | building | 5128.2 | 5172 | +0.61 | 5192 |
| minecraft:lime_glazed_terracotta | decorative | 5128.2 | 5075 | -0.74 | 5093 |
| minecraft:lime_stained_glass | decorative | 5128.2 | 5143 | +0.21 | 5160 |
| minecraft:lime_terracotta | common | 5128.2 | 5000 | -1.79 | 5017 |
| minecraft:lime_wool | decorative | 5128.2 | 5058 | -0.98 | 5070 |
| minecraft:magenta_concrete | building | 5128.2 | 5174 | +0.64 | 5191 |
| minecraft:magenta_glazed_terracotta | decorative | 5128.2 | 5119 | -0.13 | 5138 |
| minecraft:magenta_stained_glass | decorative | 5128.2 | 5120 | -0.11 | 5134 |
| minecraft:magenta_terracotta | common | 5128.2 | 5081 | -0.66 | 5093 |
| minecraft:magenta_wool | decorative | 5128.2 | 5242 | +1.59 | 5250 |
| minecraft:magma_block | hazardous | 5128.2 | 5118 | -0.14 | 5118 |
| minecraft:mangrove_leaves | decorative | 5128.2 | 5220 | +1.28 | 5242 |
| minecraft:mangrove_log | decorative | 5128.2 | 5048 | -1.12 | 5066 |
| minecraft:mangrove_planks | decorative | 5128.2 | 4976 | -2.13 | 4986 |
| minecraft:mangrove_roots | decorative | 5128.2 | 5150 | +0.30 | 5167 |
| minecraft:mangrove_wood | decorative | 5128.2 | 5078 | -0.70 | 5091 |
| minecraft:melon | functional | 5128.2 | 4987 | -1.97 | 5007 |
| minecraft:moss_block | common | 5128.2 | 5103 | -0.35 | 5117 |
| minecraft:mossy_cobblestone | building | 5128.2 | 5191 | +0.88 | 5205 |
| minecraft:mossy_stone_bricks | building | 5128.2 | 5044 | -1.18 | 5057 |
| minecraft:mud | common | 5128.2 | 5110 | -0.25 | 5126 |
| minecraft:mud_bricks | building | 5128.2 | 5111 | -0.24 | 5127 |
| minecraft:muddy_mangrove_roots | decorative | 5128.2 | 5087 | -0.58 | 5105 |
| minecraft:mushroom_stem | decorative | 5128.2 | 5016 | -1.57 | 5024 |
| minecraft:nether_bricks | building | 5128.2 | 5128 | -0.00 | 5144 |
| minecraft:nether_gold_ore | valuable | 5128.2 | 5101 | -0.38 | 5115 |
| minecraft:nether_quartz_ore | valuable | 5128.2 | 5105 | -0.32 | 5127 |
| minecraft:nether_wart_block | decorative | 5128.2 | 5106 | -0.31 | 5124 |
| minecraft:netherite_block | valuable | 5128.2 | 5207 | +1.10 | 5223 |
| minecraft:netherrack | common | 5128.2 | 5097 | -0.44 | 5114 |
| minecraft:oak_leaves | decorative | 5128.2 | 5194 | +0.92 | 5212 |
| minecraft:oak_log | decorative | 5128.2 | 5146 | +0.25 | 5161 |
| minecraft:oak_planks | decorative | 5128.2 | 5237 | +1.52 | 5255 |
| minecraft:oak_wood | decorative | 5128.2 | 5125 | -0.04 | 5136 |
| minecraft:obsidian | decorative | 5128.2 | 5055 | -1.02 | 5066 |
| minecraft:ochre_froglight | functional | 5128.2 | 5124 | -0.06 | 5135 |
| minecraft:orange_concrete | building | 5128.2 | 5169 | +0.57 | 5184 |
| minecraft:orange_glazed_terracotta | decorative | 5128.2 | 5038 | -1.26 | 5053 |
| minecraft:orange_stained_glass | decorative | 5128.2 | 5116 | -0.17 | 5133 |
| minecraft:orange_terracotta | common | 5128.2 | 5119 | -0.13 | 5141 |
| minecraft:orange_wool | decorative | 5128.2 | 5251 | +1.72 | 5266 |
| minecraft:oxidized_copper | decorative | 5128.2 | 5207 | +1.10 | 5218 |
| minecraft:oxidized_cut_copper | decorative | 5128.2 | 5222 | +1.31 | 5232 |
| minecraft:packed_ice | common | 5128.2 | 5082 | -0.65 | 5096 |
| minecraft:packed_mud | common | 5128.2 | 5055 | -1.02 | 5069 |
| minecraft:pearlescent_froglight | functional | 5128.2 | 5113 | -0.21 | 5132 |
| minecraft:pink_concrete | building | 5128.2 | 5180 | +0.72 | 5197 |
| minecraft:pink_glazed_terracotta | decorative | 5128.2 | 5138 | +0.14 | 5158 |
| minecraft:pink_stained_glass | decorative | 5128.2 | 5086 | -0.59 | 5100 |
| minecraft:pink_terracotta | common | 5128.2 | 5080 | -0.67 | 5093 |
| minecraft:pink_wool | decorative | 5128.2 | 5085 | -0.60 | 5106 |
| minecraft:podzol | common | 5128.2 | 5100 | -0.39 | 5111 |
| minecraft:polished_andesite | building | 5128.2 | 5078 | -0.70 | 5090 |
| minecraft:polished_basalt | building | 5128.2 | 5121 | -0.10 | 5129 |
| minecraft:polished_blackstone | building | 5128.2 | 5159 | +0.43 | 5175 |
| minecraft:polished_blackstone_bricks | building | 5128.2 | 5113 | -0.21 | 5133 |
| minecraft:polished_deepslate | building | 5128.2 | 5173 | +0.63 | 5182 |
| minecraft:polished_diorite | building | 5128.2 | 5065 | -0.88 | 5076 |
| minecraft:polished_granite | building | 5128.2 | 5035 | -1.30 | 5048 |
| minecraft:powder_snow | hazardous | 5128.2 | 5166 | +0.53 | 5166 |
| minecraft:prismarine | building | 5128.2 | 5037 | -1.28 | 5059 |
| minecraft:prismarine_bricks | building | 5128.2 | 5197 | +0.96 | 5215 |
| minecraft:pumpkin | functional | 5128.2 | 4987 | -1.97 | 5000 |
| minecraft:purple_concrete | building | 5128.2 | 5140 | +0.16 | 5150 |
| minecraft:purple_glazed_terracotta | decorative | 5128.2 | 5189 | +0.85 | 5208 |
| minecraft:purple_stained_glass | decorative | 5128.2 | 5172 | +0.61 | 5187 |
| minecraft:purple_terracotta | common | 5128.2 | 5177 | +0.68 | 5195 |
| minecraft:purple_wool | decorative | 5128.2 | 5149 | +0.29 | 5161 |
| minecraft:purpur_block | building | 5128.2 | 4957 | -2.39 | 4974 |
| minecraft:purpur_pillar | building | 5128.2 | 5148 | +0.28 | 5165 |
| minecraft:quartz_block | building | 5128.2 | 5119 | -0.13 | 5138 |
| minecraft:quartz_bricks | building | 5128.2 | 5135 | +0.10 | 5150 |
| minecraft:quartz_pillar | building | 5128.2 | 5069 | -0.83 | 5091 |
| minecraft:raw_copper_block | valuable | 5128.2 | 5146 | +0.25 | 5158 |
| minecraft:raw_gold_block | valuable | 5128.2 | 5085 | -0.60 | 5100 |
| minecraft:raw_iron_block | valuable | 5128.2 | 5098 | -0.42 | 5115 |
| minecraft:red_concrete | building | 5128.2 | 5126 | -0.03 | 5140 |
| minecraft:red_glazed_terracotta | decorative | 5128.2 | 4995 | -1.86 | 5008 |
| minecraft:red_mushroom_block | decorative | 5128.2 | 5189 | +0.85 | 5203 |
| minecraft:red_nether_bricks | building | 5128.2 | 5186 | +0.81 | 5195 |
| minecraft:red_sandstone | common | 5128.2 | 5193 | +0.91 | 5210 |
| minecraft:red_stained_glass | decorative | 5128.2 | 5137 | +0.12 | 5158 |
| minecraft:red_terracotta | common | 5128.2 | 5192 | +0.89 | 5212 |
| minecraft:red_wool | decorative | 5128.2 | 5182 | +0.75 | 5195 |
| minecraft:redstone_block | valuable | 5128.2 | 5106 | -0.31 | 5118 |
| minecraft:redstone_ore | valuable | 5128.2 | 5050 | -1.09 | 5066 |
| minecraft:respawn_anchor | decorative | 5128.2 | 5212 | +1.17 | 5220 |
| minecraft:rooted_dirt | common | 5128.2 | 5113 | -0.21 | 5129 |
| minecraft:sandstone | common | 5128.2 | 5093 | -0.49 | 5110 |
| minecraft:sculk | decorative | 5128.2 | 5162 | +0.47 | 5172 |
| minecraft:sea_lantern | functional | 5128.2 | 5131 | +0.04 | 5142 |
| minecraft:shroomlight | functional | 5128.2 | 5277 | +2.08 | 5296 |
| minecraft:slime_block | functional | 5128.2 | 5086 | -0.59 | 5094 |
| minecraft:smooth_basalt | common | 5128.2 | 5071 | -0.80 | 5089 |
| minecraft:smooth_quartz | building | 5128.2 | 5082 | -0.65 | 5092 |
| minecraft:smooth_red_sandstone | building | 5128.2 | 5168 | +0.56 | 5183 |
| minecraft:smooth_sandstone | building | 5128.2 | 5124 | -0.06 | 5143 |
| minecraft:smooth_stone | building | 5128.2 | 5120 | -0.11 | 5134 |
| minecraft:snow_block | common | 5128.2 | 5148 | +0.28 | 5166 |
| minecraft:soul_sand | common | 5128.2 | 5020 | -1.51 | 5037 |
| minecraft:soul_soil | common | 5128.2 | 5182 | +0.75 | 5200 |
| minecraft:spruce_leaves | decorative | 5128.2 | 5295 | +2.33 | 5322 |
| minecraft:spruce_log | decorative | 5128.2 | 5062 | -0.93 | 5084 |
| minecraft:spruce_planks | decorative | 5128.2 | 5112 | -0.23 | 5128 |
| minecraft:spruce_wood | decorative | 5128.2 | 5253 | +1.75 | 5264 |
| minecraft:stone | common | 5128.2 | 5174 | +0.64 | 5190 |
| minecraft:stone_bricks | building | 5128.2 | 5123 | -0.07 | 5141 |
| minecraft:stripped_acacia_log | decorative | 5128.2 | 5167 | +0.54 | 5180 |
| minecraft:stripped_acacia_wood | decorative | 5128.2 | 5082 | -0.65 | 5097 |
| minecraft:stripped_bamboo_block | decorative | 5128.2 | 5051 | -1.08 | 5073 |
| minecraft:stripped_birch_log | decorative | 5128.2 | 5146 | +0.25 | 5157 |
| minecraft:stripped_birch_wood | decorative | 5128.2 | 5151 | +0.32 | 5168 |
| minecraft:stripped_cherry_log | decorative | 5128.2 | 5074 | -0.76 | 5078 |
| minecraft:stripped_cherry_wood | decorative | 5128.2 | 5038 | -1.26 | 5058 |
| minecraft:stripped_crimson_hyphae | decorative | 5128.2 | 5010 | -1.65 | 5018 |
| minecraft:stripped_crimson_stem | decorative | 5128.2 | 5252 | +1.73 | 5267 |
| minecraft:stripped_dark_oak_log | decorative | 5128.2 | 5163 | +0.49 | 5181 |
| minecraft:stripped_dark_oak_wood | decorative | 5128.2 | 5187 | +0.82 | 5199 |
| minecraft:stripped_jungle_log | decorative | 5128.2 | 5138 | +0.14 | 5150 |
| minecraft:stripped_jungle_wood | decorative | 5128.2 | 5095 | -0.46 | 5104 |
| minecraft:stripped_mangrove_log | decorative | 5128.2 | 5070 | -0.81 | 5088 |
| minecraft:stripped_mangrove_wood | decorative | 5128.2 | 5183 | +0.77 | 5198 |
| minecraft:stripped_oak_log | decorative | 5128.2 | 4984 | -2.02 | 5000 |
| minecraft:stripped_oak_wood | decorative | 5128.2 | 5160 | +0.44 | 5175 |
| minecraft:stripped_spruce_log | decorative | 5128.2 | 5083 | -0.63 | 5100 |
| minecraft:stripped_spruce_wood | decorative | 5128.2 | 5120 | -0.11 | 5131 |
| minecraft:stripped_warped_hyphae | decorative | 5128.2 | 5297 | +2.36 | 5307 |
| minecraft:stripped_warped_stem | decorative | 5128.2 | 5095 | -0.46 | 5115 |
| minecraft:terracotta | common | 5128.2 | 5119 | -0.13 | 5134 |
| minecraft:tinted_glass | decorative | 5128.2 | 5085 | -0.60 | 5100 |
| minecraft:tnt | tnt | 5128.2 | 5054 | -1.04 | 4511 |
| minecraft:tuff | common | 5128.2 | 5309 | +2.53 | 5319 |
| minecraft:verdant_froglight | functional | 5128.2 | 5175 | +0.65 | 5188 |
| minecraft:warped_hyphae | decorative | 5128.2 | 5199 | +0.99 | 5206 |
| minecraft:warped_planks | decorative | 5128.2 | 5184 | +0.78 | 5201 |
| minecraft:warped_stem | decorative | 5128.2 | 5209 | +1.13 | 5227 |
| minecraft:warped_wart_block | decorative | 5128.2 | 5224 | +1.34 | 5243 |
| minecraft:water | water | 5128.2 | 5056 | -1.01 | 4946 |
| minecraft:waxed_copper_block | decorative | 5128.2 | 5203 | +1.05 | 5215 |
| minecraft:waxed_cut_copper | decorative | 5128.2 | 5005 | -1.72 | 5016 |
| minecraft:waxed_exposed_copper | decorative | 5128.2 | 5066 | -0.87 | 5084 |
| minecraft:waxed_exposed_cut_copper | decorative | 5128.2 | 5198 | +0.98 | 5216 |
| minecraft:waxed_oxidized_copper | decorative | 5128.2 | 5060 | -0.95 | 5084 |
| minecraft:waxed_oxidized_cut_copper | decorative | 5128.2 | 5102 | -0.37 | 5121 |
| minecraft:waxed_weathered_copper | decorative | 5128.2 | 5141 | +0.18 | 5157 |
| minecraft:waxed_weathered_cut_copper | decorative | 5128.2 | 5250 | +1.70 | 5262 |
| minecraft:wet_sponge | functional | 5128.2 | 5017 | -1.56 | 5027 |
| minecraft:white_concrete | building | 5128.2 | 5119 | -0.13 | 5142 |
| minecraft:white_glazed_terracotta | decorative | 5128.2 | 5033 | -1.33 | 5048 |
| minecraft:white_stained_glass | decorative | 5128.2 | 5055 | -1.02 | 5072 |
| minecraft:white_terracotta | common | 5128.2 | 5089 | -0.55 | 5094 |
| minecraft:white_wool | decorative | 5128.2 | 5097 | -0.44 | 5117 |
| minecraft:yellow_concrete | building | 5128.2 | 5197 | +0.96 | 5217 |
| minecraft:yellow_glazed_terracotta | decorative | 5128.2 | 5121 | -0.10 | 5134 |
| minecraft:yellow_stained_glass | decorative | 5128.2 | 5154 | +0.36 | 5171 |
| minecraft:yellow_terracotta | common | 5128.2 | 5125 | -0.04 | 5138 |
| minecraft:yellow_wool | decorative | 5128.2 | 5218 | +1.26 | 5229 |

</details>

## Minecraft 1.21.1

```
version 1.21.1: 331 materials, 1600000 chunk selections over 10 seeds
expected per material 0.3021%
chi-square 314.8 for 330 degrees of freedom (z -0.59)
largest single-material deviation 3.27 standard deviations
moved by adjacency 4070 (0.2544%)
minecraft:tnt                drawn 0.3016% final 0.2707%
minecraft:water              drawn 0.3021% final 0.2931%
minecraft:lava               drawn 0.3061% final 0.2955%
minecraft:air                drawn 0.2976% final 0.2903%
minecraft:diamond_block      drawn 0.3087% final 0.3098%
minecraft:ancient_debris     drawn 0.3086% final 0.3098%
minecraft:stone              drawn 0.3037% final 0.3050%
minecraft:oak_planks         drawn 0.2963% final 0.2972%
```

Before the safety rules (the draw) and after them (the final chunk material), each over 1,600,000 chunk selections:

| material | expected | drawn | after safety rules | previous implementation (classic) |
|---|---|---|---|---|
| minecraft:tnt | 0.3021% | 0.3016% | 0.2707% | 2.01% |
| minecraft:water | 0.3021% | 0.3021% | 0.2931% | 2.22% |
| minecraft:lava | 0.3021% | 0.3061% | 0.2955% | 2.07% |
| minecraft:air | 0.3021% | 0.2976% | 0.2903% | 2.32% |
| minecraft:diamond_block | 0.3021% | 0.3088% | 0.3098% | about 0.41% (its category share divided by its size) |
| minecraft:ancient_debris | 0.3021% | 0.3086% | 0.3098% | about 0.41% (its category share divided by its size) |
| minecraft:stone | 0.3021% | 0.3037% | 0.3050% | about 0.43% (its category share divided by its size) |
| minecraft:oak_planks | 0.3021% | 0.2963% | 0.2972% | about 0.11% (its category share divided by its size) |
| minecraft:cobblestone | 0.3021% | 0.3076% | 0.3085% | about 0.30% (its category share divided by its size) |
| minecraft:white_wool | 0.3021% | 0.3054% | 0.3065% | about 0.11% (its category share divided by its size) |

Previous implementation, share of all chunks by category (classic preset, drawn / final):

| category | drawn | final |
|---|---|---|
| common | 21.33% | 22.18% |
| building | 19.91% | 20.69% |
| decorative | 19.83% | 20.58% |
| valuable | 13.17% | 13.69% |
| functional | 10.04% | 10.47% |
| gravity | 0.00% | 0.00% |
| hazardous | 1.51% | 1.51% |
| infested | 2.82% | 2.26% |
| water | 2.82% | 2.22% |
| lava | 2.90% | 2.07% |
| void | 2.88% | 2.32% |
| tnt | 2.80% | 2.01% |

The previous pool had 382 blocks including 19 falling ones, drawn through category weights and regional weights, so one special block was about eight times as likely as one ordinary block. Now every one of the 331 blocks is drawn with 0.3021%.

Final share by category (this is only the number of blocks in the category, not a weight):

| category | blocks | final share |
|---|---|---|
| building | 62 | 18.78% |
| common | 45 | 13.66% |
| decorative | 161 | 48.76% |
| functional | 18 | 5.45% |
| hazardous | 3 | 0.89% |
| infested | 7 | 1.92% |
| lava | 1 | 0.30% |
| tnt | 1 | 0.27% |
| valuable | 31 | 9.39% |
| void | 1 | 0.29% |
| water | 1 | 0.29% |

<details><summary>Every block: expected, drawn, deviation, final</summary>

| block | category | expected | drawn | z | final |
|---|---|---|---|---|---|
| minecraft:acacia_leaves | decorative | 4833.8 | 4895 | +0.88 | 4909 |
| minecraft:acacia_log | decorative | 4833.8 | 4898 | +0.92 | 4908 |
| minecraft:acacia_planks | decorative | 4833.8 | 4793 | -0.59 | 4800 |
| minecraft:acacia_wood | decorative | 4833.8 | 4765 | -0.99 | 4779 |
| minecraft:air | void | 4833.8 | 4761 | -1.05 | 4644 |
| minecraft:amethyst_block | decorative | 4833.8 | 4686 | -2.13 | 4700 |
| minecraft:ancient_debris | valuable | 4833.8 | 4938 | +1.50 | 4956 |
| minecraft:andesite | common | 4833.8 | 4943 | +1.57 | 4962 |
| minecraft:azalea_leaves | decorative | 4833.8 | 4820 | -0.20 | 4830 |
| minecraft:bamboo_block | decorative | 4833.8 | 4703 | -1.88 | 4716 |
| minecraft:bamboo_mosaic | decorative | 4833.8 | 4776 | -0.83 | 4794 |
| minecraft:bamboo_planks | decorative | 4833.8 | 4903 | +1.00 | 4916 |
| minecraft:basalt | common | 4833.8 | 4871 | +0.54 | 4883 |
| minecraft:birch_leaves | decorative | 4833.8 | 4825 | -0.13 | 4838 |
| minecraft:birch_log | decorative | 4833.8 | 4730 | -1.50 | 4743 |
| minecraft:birch_planks | decorative | 4833.8 | 4858 | +0.35 | 4872 |
| minecraft:birch_wood | decorative | 4833.8 | 4838 | +0.06 | 4849 |
| minecraft:black_concrete | building | 4833.8 | 4891 | +0.82 | 4904 |
| minecraft:black_glazed_terracotta | decorative | 4833.8 | 4854 | +0.29 | 4863 |
| minecraft:black_stained_glass | decorative | 4833.8 | 4805 | -0.42 | 4814 |
| minecraft:black_terracotta | common | 4833.8 | 4919 | +1.23 | 4930 |
| minecraft:black_wool | decorative | 4833.8 | 4768 | -0.95 | 4785 |
| minecraft:blackstone | common | 4833.8 | 4876 | +0.61 | 4890 |
| minecraft:blue_concrete | building | 4833.8 | 4867 | +0.48 | 4872 |
| minecraft:blue_glazed_terracotta | decorative | 4833.8 | 4917 | +1.20 | 4932 |
| minecraft:blue_ice | common | 4833.8 | 4764 | -1.01 | 4781 |
| minecraft:blue_stained_glass | decorative | 4833.8 | 4872 | +0.55 | 4880 |
| minecraft:blue_terracotta | common | 4833.8 | 4669 | -2.37 | 4685 |
| minecraft:blue_wool | decorative | 4833.8 | 4793 | -0.59 | 4801 |
| minecraft:bone_block | functional | 4833.8 | 4774 | -0.86 | 4791 |
| minecraft:bookshelf | functional | 4833.8 | 4835 | +0.02 | 4851 |
| minecraft:bricks | building | 4833.8 | 4756 | -1.12 | 4768 |
| minecraft:brown_concrete | building | 4833.8 | 4932 | +1.41 | 4944 |
| minecraft:brown_glazed_terracotta | decorative | 4833.8 | 4909 | +1.08 | 4919 |
| minecraft:brown_mushroom_block | decorative | 4833.8 | 5017 | +2.64 | 5032 |
| minecraft:brown_stained_glass | decorative | 4833.8 | 4872 | +0.55 | 4889 |
| minecraft:brown_terracotta | common | 4833.8 | 4884 | +0.72 | 4894 |
| minecraft:brown_wool | decorative | 4833.8 | 4893 | +0.85 | 4909 |
| minecraft:budding_amethyst | decorative | 4833.8 | 4914 | +1.15 | 4924 |
| minecraft:calcite | common | 4833.8 | 4874 | +0.58 | 4882 |
| minecraft:carved_pumpkin | functional | 4833.8 | 4863 | +0.42 | 4872 |
| minecraft:cherry_leaves | decorative | 4833.8 | 4923 | +1.28 | 4933 |
| minecraft:cherry_log | decorative | 4833.8 | 4769 | -0.93 | 4784 |
| minecraft:cherry_planks | decorative | 4833.8 | 4824 | -0.14 | 4840 |
| minecraft:cherry_wood | decorative | 4833.8 | 4719 | -1.65 | 4730 |
| minecraft:chiseled_deepslate | building | 4833.8 | 4786 | -0.69 | 4797 |
| minecraft:chiseled_nether_bricks | building | 4833.8 | 4867 | +0.48 | 4882 |
| minecraft:chiseled_polished_blackstone | building | 4833.8 | 4848 | +0.20 | 4858 |
| minecraft:chiseled_quartz_block | building | 4833.8 | 4725 | -1.57 | 4734 |
| minecraft:chiseled_red_sandstone | building | 4833.8 | 4753 | -1.16 | 4766 |
| minecraft:chiseled_sandstone | building | 4833.8 | 4762 | -1.03 | 4779 |
| minecraft:chiseled_stone_bricks | building | 4833.8 | 4962 | +1.85 | 4969 |
| minecraft:chiseled_tuff | building | 4833.8 | 4828 | -0.08 | 4835 |
| minecraft:chiseled_tuff_bricks | building | 4833.8 | 4863 | +0.42 | 4869 |
| minecraft:clay | common | 4833.8 | 4783 | -0.73 | 4800 |
| minecraft:coal_block | valuable | 4833.8 | 4812 | -0.31 | 4827 |
| minecraft:coal_ore | valuable | 4833.8 | 4857 | +0.33 | 4878 |
| minecraft:coarse_dirt | common | 4833.8 | 4929 | +1.37 | 4951 |
| minecraft:cobbled_deepslate | decorative | 4833.8 | 4759 | -1.08 | 4774 |
| minecraft:cobblestone | building | 4833.8 | 4922 | +1.27 | 4936 |
| minecraft:cobweb | hazardous | 4833.8 | 4769 | -0.93 | 4769 |
| minecraft:copper_ore | valuable | 4833.8 | 4780 | -0.78 | 4794 |
| minecraft:cracked_deepslate_bricks | building | 4833.8 | 4854 | +0.29 | 4866 |
| minecraft:cracked_deepslate_tiles | decorative | 4833.8 | 4695 | -2.00 | 4701 |
| minecraft:cracked_nether_bricks | building | 4833.8 | 4946 | +1.62 | 4966 |
| minecraft:cracked_polished_blackstone_bricks | building | 4833.8 | 4710 | -1.78 | 4726 |
| minecraft:cracked_stone_bricks | building | 4833.8 | 4781 | -0.76 | 4795 |
| minecraft:crafting_table | functional | 4833.8 | 4862 | +0.41 | 4875 |
| minecraft:crimson_hyphae | decorative | 4833.8 | 4793 | -0.59 | 4804 |
| minecraft:crimson_planks | decorative | 4833.8 | 4761 | -1.05 | 4776 |
| minecraft:crimson_stem | decorative | 4833.8 | 4705 | -1.86 | 4717 |
| minecraft:crying_obsidian | decorative | 4833.8 | 4731 | -1.48 | 4743 |
| minecraft:cut_red_sandstone | building | 4833.8 | 4806 | -0.40 | 4823 |
| minecraft:cut_sandstone | building | 4833.8 | 4926 | +1.33 | 4934 |
| minecraft:cyan_concrete | building | 4833.8 | 4996 | +2.34 | 5008 |
| minecraft:cyan_glazed_terracotta | decorative | 4833.8 | 4831 | -0.04 | 4842 |
| minecraft:cyan_stained_glass | decorative | 4833.8 | 4827 | -0.10 | 4837 |
| minecraft:cyan_terracotta | common | 4833.8 | 4799 | -0.50 | 4813 |
| minecraft:cyan_wool | decorative | 4833.8 | 4740 | -1.35 | 4748 |
| minecraft:dark_oak_leaves | decorative | 4833.8 | 4791 | -0.62 | 4804 |
| minecraft:dark_oak_log | decorative | 4833.8 | 4856 | +0.32 | 4873 |
| minecraft:dark_oak_planks | decorative | 4833.8 | 4836 | +0.03 | 4852 |
| minecraft:dark_oak_wood | decorative | 4833.8 | 4756 | -1.12 | 4772 |
| minecraft:dark_prismarine | building | 4833.8 | 4867 | +0.48 | 4874 |
| minecraft:dead_brain_coral_block | decorative | 4833.8 | 4924 | +1.30 | 4935 |
| minecraft:dead_bubble_coral_block | decorative | 4833.8 | 4864 | +0.43 | 4873 |
| minecraft:dead_fire_coral_block | decorative | 4833.8 | 4982 | +2.13 | 5001 |
| minecraft:dead_horn_coral_block | decorative | 4833.8 | 4797 | -0.53 | 4810 |
| minecraft:dead_tube_coral_block | decorative | 4833.8 | 4866 | +0.46 | 4879 |
| minecraft:deepslate | common | 4833.8 | 4667 | -2.40 | 4685 |
| minecraft:deepslate_bricks | building | 4833.8 | 4877 | +0.62 | 4899 |
| minecraft:deepslate_coal_ore | valuable | 4833.8 | 4897 | +0.91 | 4912 |
| minecraft:deepslate_copper_ore | valuable | 4833.8 | 4804 | -0.43 | 4820 |
| minecraft:deepslate_diamond_ore | valuable | 4833.8 | 4873 | +0.56 | 4892 |
| minecraft:deepslate_emerald_ore | valuable | 4833.8 | 4841 | +0.10 | 4852 |
| minecraft:deepslate_gold_ore | valuable | 4833.8 | 4775 | -0.85 | 4784 |
| minecraft:deepslate_iron_ore | valuable | 4833.8 | 4874 | +0.58 | 4886 |
| minecraft:deepslate_lapis_ore | valuable | 4833.8 | 4825 | -0.13 | 4838 |
| minecraft:deepslate_redstone_ore | valuable | 4833.8 | 4732 | -1.47 | 4741 |
| minecraft:deepslate_tiles | decorative | 4833.8 | 4829 | -0.07 | 4838 |
| minecraft:diamond_block | valuable | 4833.8 | 4940 | +1.53 | 4957 |
| minecraft:diamond_ore | valuable | 4833.8 | 4838 | +0.06 | 4847 |
| minecraft:diorite | common | 4833.8 | 4783 | -0.73 | 4798 |
| minecraft:dirt | common | 4833.8 | 4917 | +1.20 | 4932 |
| minecraft:dried_kelp_block | functional | 4833.8 | 4944 | +1.59 | 4959 |
| minecraft:dripstone_block | common | 4833.8 | 4951 | +1.69 | 4970 |
| minecraft:emerald_block | valuable | 4833.8 | 4774 | -0.86 | 4788 |
| minecraft:emerald_ore | valuable | 4833.8 | 4951 | +1.69 | 4968 |
| minecraft:end_stone | common | 4833.8 | 4764 | -1.01 | 4784 |
| minecraft:end_stone_bricks | building | 4833.8 | 4718 | -1.67 | 4727 |
| minecraft:flowering_azalea_leaves | decorative | 4833.8 | 4844 | +0.15 | 4861 |
| minecraft:gilded_blackstone | valuable | 4833.8 | 4846 | +0.18 | 4865 |
| minecraft:glass | decorative | 4833.8 | 4809 | -0.36 | 4823 |
| minecraft:glowstone | functional | 4833.8 | 4821 | -0.18 | 4837 |
| minecraft:gold_block | valuable | 4833.8 | 4773 | -0.88 | 4786 |
| minecraft:gold_ore | valuable | 4833.8 | 4779 | -0.79 | 4792 |
| minecraft:granite | common | 4833.8 | 4868 | +0.49 | 4882 |
| minecraft:gray_concrete | building | 4833.8 | 4829 | -0.07 | 4845 |
| minecraft:gray_glazed_terracotta | decorative | 4833.8 | 4915 | +1.17 | 4926 |
| minecraft:gray_stained_glass | decorative | 4833.8 | 4894 | +0.87 | 4903 |
| minecraft:gray_terracotta | common | 4833.8 | 4791 | -0.62 | 4807 |
| minecraft:gray_wool | decorative | 4833.8 | 4841 | +0.10 | 4851 |
| minecraft:green_concrete | building | 4833.8 | 4917 | +1.20 | 4930 |
| minecraft:green_glazed_terracotta | decorative | 4833.8 | 4847 | +0.19 | 4858 |
| minecraft:green_stained_glass | decorative | 4833.8 | 4957 | +1.77 | 4971 |
| minecraft:green_terracotta | common | 4833.8 | 4858 | +0.35 | 4867 |
| minecraft:green_wool | decorative | 4833.8 | 4894 | +0.87 | 4906 |
| minecraft:hay_block | functional | 4833.8 | 4774 | -0.86 | 4795 |
| minecraft:honey_block | functional | 4833.8 | 4762 | -1.03 | 4776 |
| minecraft:honeycomb_block | decorative | 4833.8 | 4607 | -3.27 | 4618 |
| minecraft:infested_chiseled_stone_bricks | infested | 4833.8 | 4856 | +0.32 | 4402 |
| minecraft:infested_cobblestone | infested | 4833.8 | 4915 | +1.17 | 4483 |
| minecraft:infested_cracked_stone_bricks | infested | 4833.8 | 4849 | +0.22 | 4404 |
| minecraft:infested_deepslate | infested | 4833.8 | 4759 | -1.08 | 4310 |
| minecraft:infested_mossy_stone_bricks | infested | 4833.8 | 4751 | -1.19 | 4301 |
| minecraft:infested_stone | infested | 4833.8 | 4895 | +0.88 | 4417 |
| minecraft:infested_stone_bricks | infested | 4833.8 | 4806 | -0.40 | 4369 |
| minecraft:iron_block | valuable | 4833.8 | 4796 | -0.55 | 4807 |
| minecraft:iron_ore | valuable | 4833.8 | 4829 | -0.07 | 4846 |
| minecraft:jack_o_lantern | functional | 4833.8 | 4867 | +0.48 | 4879 |
| minecraft:jungle_leaves | decorative | 4833.8 | 4793 | -0.59 | 4805 |
| minecraft:jungle_log | decorative | 4833.8 | 4768 | -0.95 | 4781 |
| minecraft:jungle_planks | decorative | 4833.8 | 4867 | +0.48 | 4877 |
| minecraft:jungle_wood | decorative | 4833.8 | 4989 | +2.24 | 5003 |
| minecraft:lapis_block | valuable | 4833.8 | 4899 | +0.94 | 4919 |
| minecraft:lapis_ore | valuable | 4833.8 | 4881 | +0.68 | 4892 |
| minecraft:lava | lava | 4833.8 | 4897 | +0.91 | 4728 |
| minecraft:light_blue_concrete | building | 4833.8 | 4880 | +0.66 | 4892 |
| minecraft:light_blue_glazed_terracotta | decorative | 4833.8 | 4924 | +1.30 | 4937 |
| minecraft:light_blue_stained_glass | decorative | 4833.8 | 4806 | -0.40 | 4816 |
| minecraft:light_blue_terracotta | common | 4833.8 | 4912 | +1.13 | 4918 |
| minecraft:light_blue_wool | decorative | 4833.8 | 4812 | -0.31 | 4827 |
| minecraft:light_gray_concrete | building | 4833.8 | 4835 | +0.02 | 4845 |
| minecraft:light_gray_glazed_terracotta | decorative | 4833.8 | 4797 | -0.53 | 4805 |
| minecraft:light_gray_stained_glass | decorative | 4833.8 | 4933 | +1.43 | 4948 |
| minecraft:light_gray_terracotta | common | 4833.8 | 4832 | -0.03 | 4844 |
| minecraft:light_gray_wool | decorative | 4833.8 | 4801 | -0.47 | 4814 |
| minecraft:lime_concrete | building | 4833.8 | 4845 | +0.16 | 4855 |
| minecraft:lime_glazed_terracotta | decorative | 4833.8 | 4947 | +1.63 | 4956 |
| minecraft:lime_stained_glass | decorative | 4833.8 | 4832 | -0.03 | 4846 |
| minecraft:lime_terracotta | common | 4833.8 | 4887 | +0.77 | 4899 |
| minecraft:lime_wool | decorative | 4833.8 | 4959 | +1.80 | 4968 |
| minecraft:magenta_concrete | building | 4833.8 | 4853 | +0.28 | 4863 |
| minecraft:magenta_glazed_terracotta | decorative | 4833.8 | 4804 | -0.43 | 4819 |
| minecraft:magenta_stained_glass | decorative | 4833.8 | 4796 | -0.55 | 4811 |
| minecraft:magenta_terracotta | common | 4833.8 | 4836 | +0.03 | 4844 |
| minecraft:magenta_wool | decorative | 4833.8 | 4802 | -0.46 | 4817 |
| minecraft:magma_block | hazardous | 4833.8 | 4770 | -0.92 | 4770 |
| minecraft:mangrove_leaves | decorative | 4833.8 | 4767 | -0.96 | 4776 |
| minecraft:mangrove_log | decorative | 4833.8 | 4801 | -0.47 | 4811 |
| minecraft:mangrove_planks | decorative | 4833.8 | 4874 | +0.58 | 4884 |
| minecraft:mangrove_roots | decorative | 4833.8 | 4865 | +0.45 | 4878 |
| minecraft:mangrove_wood | decorative | 4833.8 | 4795 | -0.56 | 4804 |
| minecraft:melon | functional | 4833.8 | 4798 | -0.52 | 4809 |
| minecraft:moss_block | common | 4833.8 | 4924 | +1.30 | 4933 |
| minecraft:mossy_cobblestone | building | 4833.8 | 4852 | +0.26 | 4861 |
| minecraft:mossy_stone_bricks | building | 4833.8 | 4871 | +0.54 | 4881 |
| minecraft:mud | common | 4833.8 | 4823 | -0.16 | 4836 |
| minecraft:mud_bricks | building | 4833.8 | 4697 | -1.97 | 4713 |
| minecraft:muddy_mangrove_roots | decorative | 4833.8 | 4799 | -0.50 | 4810 |
| minecraft:mushroom_stem | decorative | 4833.8 | 4797 | -0.53 | 4810 |
| minecraft:nether_bricks | building | 4833.8 | 4752 | -1.18 | 4762 |
| minecraft:nether_gold_ore | valuable | 4833.8 | 4814 | -0.29 | 4828 |
| minecraft:nether_quartz_ore | valuable | 4833.8 | 4775 | -0.85 | 4783 |
| minecraft:nether_wart_block | decorative | 4833.8 | 4829 | -0.07 | 4837 |
| minecraft:netherite_block | valuable | 4833.8 | 4769 | -0.93 | 4780 |
| minecraft:netherrack | common | 4833.8 | 4832 | -0.03 | 4852 |
| minecraft:oak_leaves | decorative | 4833.8 | 4843 | +0.13 | 4857 |
| minecraft:oak_log | decorative | 4833.8 | 4775 | -0.85 | 4797 |
| minecraft:oak_planks | decorative | 4833.8 | 4741 | -1.34 | 4755 |
| minecraft:oak_wood | decorative | 4833.8 | 4800 | -0.49 | 4810 |
| minecraft:obsidian | decorative | 4833.8 | 4813 | -0.30 | 4830 |
| minecraft:ochre_froglight | functional | 4833.8 | 4827 | -0.10 | 4835 |
| minecraft:orange_concrete | building | 4833.8 | 4818 | -0.23 | 4833 |
| minecraft:orange_glazed_terracotta | decorative | 4833.8 | 4883 | +0.71 | 4903 |
| minecraft:orange_stained_glass | decorative | 4833.8 | 4827 | -0.10 | 4841 |
| minecraft:orange_terracotta | common | 4833.8 | 4894 | +0.87 | 4905 |
| minecraft:orange_wool | decorative | 4833.8 | 4847 | +0.19 | 4867 |
| minecraft:oxidized_chiseled_copper | decorative | 4833.8 | 4915 | +1.17 | 4926 |
| minecraft:oxidized_copper | decorative | 4833.8 | 4880 | +0.66 | 4889 |
| minecraft:oxidized_copper_bulb | decorative | 4833.8 | 4817 | -0.24 | 4827 |
| minecraft:oxidized_copper_grate | decorative | 4833.8 | 4777 | -0.82 | 4790 |
| minecraft:oxidized_cut_copper | decorative | 4833.8 | 4852 | +0.26 | 4860 |
| minecraft:packed_ice | common | 4833.8 | 4840 | +0.09 | 4846 |
| minecraft:packed_mud | common | 4833.8 | 4744 | -1.29 | 4757 |
| minecraft:pearlescent_froglight | functional | 4833.8 | 4848 | +0.20 | 4863 |
| minecraft:pink_concrete | building | 4833.8 | 4807 | -0.39 | 4819 |
| minecraft:pink_glazed_terracotta | decorative | 4833.8 | 4944 | +1.59 | 4962 |
| minecraft:pink_stained_glass | decorative | 4833.8 | 4919 | +1.23 | 4938 |
| minecraft:pink_terracotta | common | 4833.8 | 4905 | +1.03 | 4912 |
| minecraft:pink_wool | decorative | 4833.8 | 4818 | -0.23 | 4822 |
| minecraft:podzol | common | 4833.8 | 4797 | -0.53 | 4807 |
| minecraft:polished_andesite | building | 4833.8 | 4807 | -0.39 | 4822 |
| minecraft:polished_basalt | building | 4833.8 | 4846 | +0.18 | 4857 |
| minecraft:polished_blackstone | building | 4833.8 | 4808 | -0.37 | 4820 |
| minecraft:polished_blackstone_bricks | building | 4833.8 | 4853 | +0.28 | 4866 |
| minecraft:polished_deepslate | building | 4833.8 | 4799 | -0.50 | 4808 |
| minecraft:polished_diorite | building | 4833.8 | 4802 | -0.46 | 4819 |
| minecraft:polished_granite | building | 4833.8 | 4764 | -1.01 | 4774 |
| minecraft:polished_tuff | building | 4833.8 | 4808 | -0.37 | 4821 |
| minecraft:powder_snow | hazardous | 4833.8 | 4757 | -1.11 | 4757 |
| minecraft:prismarine | building | 4833.8 | 4827 | -0.10 | 4837 |
| minecraft:prismarine_bricks | building | 4833.8 | 4959 | +1.80 | 4975 |
| minecraft:pumpkin | functional | 4833.8 | 4800 | -0.49 | 4814 |
| minecraft:purple_concrete | building | 4833.8 | 4852 | +0.26 | 4869 |
| minecraft:purple_glazed_terracotta | decorative | 4833.8 | 4766 | -0.98 | 4773 |
| minecraft:purple_stained_glass | decorative | 4833.8 | 4768 | -0.95 | 4779 |
| minecraft:purple_terracotta | common | 4833.8 | 4837 | +0.05 | 4851 |
| minecraft:purple_wool | decorative | 4833.8 | 4737 | -1.39 | 4752 |
| minecraft:purpur_block | building | 4833.8 | 4925 | +1.31 | 4940 |
| minecraft:purpur_pillar | building | 4833.8 | 4733 | -1.45 | 4748 |
| minecraft:quartz_block | building | 4833.8 | 4735 | -1.42 | 4750 |
| minecraft:quartz_bricks | building | 4833.8 | 4948 | +1.64 | 4966 |
| minecraft:quartz_pillar | building | 4833.8 | 4815 | -0.27 | 4834 |
| minecraft:raw_copper_block | valuable | 4833.8 | 4942 | +1.56 | 4959 |
| minecraft:raw_gold_block | valuable | 4833.8 | 4882 | +0.69 | 4895 |
| minecraft:raw_iron_block | valuable | 4833.8 | 4809 | -0.36 | 4828 |
| minecraft:red_concrete | building | 4833.8 | 4711 | -1.77 | 4723 |
| minecraft:red_glazed_terracotta | decorative | 4833.8 | 4846 | +0.18 | 4860 |
| minecraft:red_mushroom_block | decorative | 4833.8 | 4822 | -0.17 | 4837 |
| minecraft:red_nether_bricks | building | 4833.8 | 4811 | -0.33 | 4824 |
| minecraft:red_sandstone | common | 4833.8 | 4741 | -1.34 | 4761 |
| minecraft:red_stained_glass | decorative | 4833.8 | 4876 | +0.61 | 4883 |
| minecraft:red_terracotta | common | 4833.8 | 4804 | -0.43 | 4818 |
| minecraft:red_wool | decorative | 4833.8 | 4810 | -0.34 | 4821 |
| minecraft:redstone_block | valuable | 4833.8 | 4820 | -0.20 | 4826 |
| minecraft:redstone_ore | valuable | 4833.8 | 4713 | -1.74 | 4726 |
| minecraft:respawn_anchor | decorative | 4833.8 | 4895 | +0.88 | 4911 |
| minecraft:rooted_dirt | common | 4833.8 | 4867 | +0.48 | 4880 |
| minecraft:sandstone | common | 4833.8 | 4929 | +1.37 | 4942 |
| minecraft:sculk | decorative | 4833.8 | 4741 | -1.34 | 4754 |
| minecraft:sea_lantern | functional | 4833.8 | 4984 | +2.16 | 4995 |
| minecraft:shroomlight | functional | 4833.8 | 4911 | +1.11 | 4924 |
| minecraft:slime_block | functional | 4833.8 | 4801 | -0.47 | 4815 |
| minecraft:smooth_basalt | common | 4833.8 | 4803 | -0.44 | 4820 |
| minecraft:smooth_quartz | building | 4833.8 | 4811 | -0.33 | 4829 |
| minecraft:smooth_red_sandstone | building | 4833.8 | 4843 | +0.13 | 4851 |
| minecraft:smooth_sandstone | building | 4833.8 | 4853 | +0.28 | 4866 |
| minecraft:smooth_stone | building | 4833.8 | 4834 | +0.00 | 4843 |
| minecraft:snow_block | common | 4833.8 | 4827 | -0.10 | 4837 |
| minecraft:soul_sand | common | 4833.8 | 4836 | +0.03 | 4851 |
| minecraft:soul_soil | common | 4833.8 | 4985 | +2.18 | 4996 |
| minecraft:spruce_leaves | decorative | 4833.8 | 4799 | -0.50 | 4807 |
| minecraft:spruce_log | decorative | 4833.8 | 4807 | -0.39 | 4815 |
| minecraft:spruce_planks | decorative | 4833.8 | 4726 | -1.55 | 4740 |
| minecraft:spruce_wood | decorative | 4833.8 | 4863 | +0.42 | 4877 |
| minecraft:stone | common | 4833.8 | 4859 | +0.36 | 4880 |
| minecraft:stone_bricks | building | 4833.8 | 4880 | +0.66 | 4888 |
| minecraft:stripped_acacia_log | decorative | 4833.8 | 4759 | -1.08 | 4769 |
| minecraft:stripped_acacia_wood | decorative | 4833.8 | 4819 | -0.21 | 4835 |
| minecraft:stripped_bamboo_block | decorative | 4833.8 | 4754 | -1.15 | 4771 |
| minecraft:stripped_birch_log | decorative | 4833.8 | 4994 | +2.31 | 5016 |
| minecraft:stripped_birch_wood | decorative | 4833.8 | 4899 | +0.94 | 4911 |
| minecraft:stripped_cherry_log | decorative | 4833.8 | 4797 | -0.53 | 4806 |
| minecraft:stripped_cherry_wood | decorative | 4833.8 | 4845 | +0.16 | 4854 |
| minecraft:stripped_crimson_hyphae | decorative | 4833.8 | 4945 | +1.60 | 4954 |
| minecraft:stripped_crimson_stem | decorative | 4833.8 | 4905 | +1.03 | 4924 |
| minecraft:stripped_dark_oak_log | decorative | 4833.8 | 4807 | -0.39 | 4816 |
| minecraft:stripped_dark_oak_wood | decorative | 4833.8 | 4863 | +0.42 | 4873 |
| minecraft:stripped_jungle_log | decorative | 4833.8 | 4797 | -0.53 | 4812 |
| minecraft:stripped_jungle_wood | decorative | 4833.8 | 4759 | -1.08 | 4774 |
| minecraft:stripped_mangrove_log | decorative | 4833.8 | 4822 | -0.17 | 4833 |
| minecraft:stripped_mangrove_wood | decorative | 4833.8 | 4848 | +0.20 | 4859 |
| minecraft:stripped_oak_log | decorative | 4833.8 | 4836 | +0.03 | 4846 |
| minecraft:stripped_oak_wood | decorative | 4833.8 | 4708 | -1.81 | 4723 |
| minecraft:stripped_spruce_log | decorative | 4833.8 | 4800 | -0.49 | 4807 |
| minecraft:stripped_spruce_wood | decorative | 4833.8 | 4855 | +0.30 | 4864 |
| minecraft:stripped_warped_hyphae | decorative | 4833.8 | 4895 | +0.88 | 4913 |
| minecraft:stripped_warped_stem | decorative | 4833.8 | 4878 | +0.64 | 4895 |
| minecraft:terracotta | common | 4833.8 | 4821 | -0.18 | 4834 |
| minecraft:tinted_glass | decorative | 4833.8 | 4828 | -0.08 | 4837 |
| minecraft:tnt | tnt | 4833.8 | 4826 | -0.11 | 4331 |
| minecraft:tuff | common | 4833.8 | 4789 | -0.65 | 4809 |
| minecraft:tuff_bricks | building | 4833.8 | 4868 | +0.49 | 4881 |
| minecraft:verdant_froglight | functional | 4833.8 | 4692 | -2.04 | 4705 |
| minecraft:warped_hyphae | decorative | 4833.8 | 4887 | +0.77 | 4905 |
| minecraft:warped_planks | decorative | 4833.8 | 4796 | -0.55 | 4814 |
| minecraft:warped_stem | decorative | 4833.8 | 4839 | +0.07 | 4848 |
| minecraft:warped_wart_block | decorative | 4833.8 | 4954 | +1.73 | 4967 |
| minecraft:water | water | 4833.8 | 4834 | +0.00 | 4690 |
| minecraft:waxed_chiseled_copper | decorative | 4833.8 | 4807 | -0.39 | 4825 |
| minecraft:waxed_copper_block | decorative | 4833.8 | 4780 | -0.78 | 4794 |
| minecraft:waxed_copper_bulb | decorative | 4833.8 | 4777 | -0.82 | 4785 |
| minecraft:waxed_copper_grate | decorative | 4833.8 | 4931 | +1.40 | 4945 |
| minecraft:waxed_cut_copper | decorative | 4833.8 | 4915 | +1.17 | 4930 |
| minecraft:waxed_exposed_chiseled_copper | decorative | 4833.8 | 4855 | +0.30 | 4864 |
| minecraft:waxed_exposed_copper | decorative | 4833.8 | 4960 | +1.82 | 4970 |
| minecraft:waxed_exposed_copper_bulb | decorative | 4833.8 | 4941 | +1.54 | 4952 |
| minecraft:waxed_exposed_copper_grate | decorative | 4833.8 | 4803 | -0.44 | 4810 |
| minecraft:waxed_exposed_cut_copper | decorative | 4833.8 | 4945 | +1.60 | 4954 |
| minecraft:waxed_oxidized_chiseled_copper | decorative | 4833.8 | 4815 | -0.27 | 4824 |
| minecraft:waxed_oxidized_copper | decorative | 4833.8 | 4858 | +0.35 | 4871 |
| minecraft:waxed_oxidized_copper_bulb | decorative | 4833.8 | 4748 | -1.24 | 4759 |
| minecraft:waxed_oxidized_copper_grate | decorative | 4833.8 | 4745 | -1.28 | 4762 |
| minecraft:waxed_oxidized_cut_copper | decorative | 4833.8 | 4874 | +0.58 | 4883 |
| minecraft:waxed_weathered_chiseled_copper | decorative | 4833.8 | 4822 | -0.17 | 4836 |
| minecraft:waxed_weathered_copper | decorative | 4833.8 | 4825 | -0.13 | 4833 |
| minecraft:waxed_weathered_copper_bulb | decorative | 4833.8 | 4794 | -0.57 | 4806 |
| minecraft:waxed_weathered_copper_grate | decorative | 4833.8 | 4930 | +1.39 | 4942 |
| minecraft:waxed_weathered_cut_copper | decorative | 4833.8 | 4801 | -0.47 | 4814 |
| minecraft:wet_sponge | functional | 4833.8 | 4774 | -0.86 | 4789 |
| minecraft:white_concrete | building | 4833.8 | 4818 | -0.23 | 4832 |
| minecraft:white_glazed_terracotta | decorative | 4833.8 | 4735 | -1.42 | 4747 |
| minecraft:white_stained_glass | decorative | 4833.8 | 4774 | -0.86 | 4787 |
| minecraft:white_terracotta | common | 4833.8 | 4795 | -0.56 | 4804 |
| minecraft:white_wool | decorative | 4833.8 | 4886 | +0.75 | 4904 |
| minecraft:yellow_concrete | building | 4833.8 | 4805 | -0.42 | 4817 |
| minecraft:yellow_glazed_terracotta | decorative | 4833.8 | 4859 | +0.36 | 4870 |
| minecraft:yellow_stained_glass | decorative | 4833.8 | 4844 | +0.15 | 4854 |
| minecraft:yellow_terracotta | common | 4833.8 | 4863 | +0.42 | 4876 |
| minecraft:yellow_wool | decorative | 4833.8 | 4907 | +1.05 | 4916 |

</details>

## Minecraft 1.21.11

```
version 1.21.11: 341 materials, 1600000 chunk selections over 10 seeds
expected per material 0.2933%
chi-square 356.5 for 340 degrees of freedom (z 0.63)
largest single-material deviation 2.95 standard deviations
moved by adjacency 3696 (0.2310%)
minecraft:tnt                drawn 0.2949% final 0.2653%
minecraft:water              drawn 0.2929% final 0.2859%
minecraft:lava               drawn 0.3017% final 0.2909%
minecraft:air                drawn 0.2881% final 0.2814%
minecraft:diamond_block      drawn 0.2868% final 0.2875%
minecraft:ancient_debris     drawn 0.2990% final 0.2999%
minecraft:stone              drawn 0.2967% final 0.2976%
minecraft:oak_planks         drawn 0.2923% final 0.2929%
```

Before the safety rules (the draw) and after them (the final chunk material), each over 1,600,000 chunk selections:

| material | expected | drawn | after safety rules | previous implementation (classic) |
|---|---|---|---|---|
| minecraft:tnt | 0.2933% | 0.2949% | 0.2652% | 2.01% |
| minecraft:water | 0.2933% | 0.2929% | 0.2859% | 2.22% |
| minecraft:lava | 0.2933% | 0.3017% | 0.2909% | 2.07% |
| minecraft:air | 0.2933% | 0.2881% | 0.2814% | 2.32% |
| minecraft:diamond_block | 0.2933% | 0.2868% | 0.2875% | about 0.41% (its category share divided by its size) |
| minecraft:ancient_debris | 0.2933% | 0.2990% | 0.2999% | about 0.41% (its category share divided by its size) |
| minecraft:stone | 0.2933% | 0.2967% | 0.2976% | about 0.43% (its category share divided by its size) |
| minecraft:oak_planks | 0.2933% | 0.2923% | 0.2929% | about 0.11% (its category share divided by its size) |
| minecraft:cobblestone | 0.2933% | 0.2879% | 0.2884% | about 0.30% (its category share divided by its size) |
| minecraft:white_wool | 0.2933% | 0.2938% | 0.2944% | about 0.11% (its category share divided by its size) |

Previous implementation, share of all chunks by category (classic preset, drawn / final):

| category | drawn | final |
|---|---|---|
| common | 21.33% | 22.18% |
| building | 19.91% | 20.69% |
| decorative | 19.83% | 20.58% |
| valuable | 13.17% | 13.69% |
| functional | 10.04% | 10.47% |
| gravity | 0.00% | 0.00% |
| hazardous | 1.51% | 1.51% |
| infested | 2.82% | 2.26% |
| water | 2.82% | 2.22% |
| lava | 2.90% | 2.07% |
| void | 2.88% | 2.32% |
| tnt | 2.80% | 2.01% |

The previous pool had 382 blocks including 19 falling ones, drawn through category weights and regional weights, so one special block was about eight times as likely as one ordinary block. Now every one of the 341 blocks is drawn with 0.2933%.

Final share by category (this is only the number of blocks in the category, not a weight):

| category | blocks | final share |
|---|---|---|
| building | 64 | 18.76% |
| common | 45 | 13.29% |
| decorative | 169 | 49.70% |
| functional | 18 | 5.30% |
| hazardous | 3 | 0.88% |
| infested | 7 | 1.86% |
| lava | 1 | 0.29% |
| tnt | 1 | 0.27% |
| valuable | 31 | 9.09% |
| void | 1 | 0.28% |
| water | 1 | 0.29% |

<details><summary>Every block: expected, drawn, deviation, final</summary>

| block | category | expected | drawn | z | final |
|---|---|---|---|---|---|
| minecraft:acacia_leaves | decorative | 4692.1 | 4763 | +1.04 | 4772 |
| minecraft:acacia_log | decorative | 4692.1 | 4716 | +0.35 | 4724 |
| minecraft:acacia_planks | decorative | 4692.1 | 4663 | -0.43 | 4675 |
| minecraft:acacia_wood | decorative | 4692.1 | 4700 | +0.12 | 4713 |
| minecraft:air | void | 4692.1 | 4609 | -1.21 | 4503 |
| minecraft:amethyst_block | decorative | 4692.1 | 4519 | -2.53 | 4529 |
| minecraft:ancient_debris | valuable | 4692.1 | 4784 | +1.34 | 4799 |
| minecraft:andesite | common | 4692.1 | 4730 | +0.55 | 4744 |
| minecraft:azalea_leaves | decorative | 4692.1 | 4749 | +0.83 | 4754 |
| minecraft:bamboo_block | decorative | 4692.1 | 4570 | -1.78 | 4581 |
| minecraft:bamboo_mosaic | decorative | 4692.1 | 4658 | -0.50 | 4673 |
| minecraft:bamboo_planks | decorative | 4692.1 | 4687 | -0.07 | 4702 |
| minecraft:basalt | common | 4692.1 | 4740 | +0.70 | 4752 |
| minecraft:birch_leaves | decorative | 4692.1 | 4719 | +0.39 | 4726 |
| minecraft:birch_log | decorative | 4692.1 | 4599 | -1.36 | 4613 |
| minecraft:birch_planks | decorative | 4692.1 | 4742 | +0.73 | 4753 |
| minecraft:birch_wood | decorative | 4692.1 | 4680 | -0.18 | 4692 |
| minecraft:black_concrete | building | 4692.1 | 4735 | +0.63 | 4746 |
| minecraft:black_glazed_terracotta | decorative | 4692.1 | 4687 | -0.07 | 4697 |
| minecraft:black_stained_glass | decorative | 4692.1 | 4623 | -1.01 | 4634 |
| minecraft:black_terracotta | common | 4692.1 | 4740 | +0.70 | 4754 |
| minecraft:black_wool | decorative | 4692.1 | 4724 | +0.47 | 4731 |
| minecraft:blackstone | common | 4692.1 | 4692 | -0.00 | 4701 |
| minecraft:blue_concrete | building | 4692.1 | 4724 | +0.47 | 4731 |
| minecraft:blue_glazed_terracotta | decorative | 4692.1 | 4742 | +0.73 | 4750 |
| minecraft:blue_ice | common | 4692.1 | 4758 | +0.96 | 4773 |
| minecraft:blue_stained_glass | decorative | 4692.1 | 4658 | -0.50 | 4672 |
| minecraft:blue_terracotta | common | 4692.1 | 4647 | -0.66 | 4653 |
| minecraft:blue_wool | decorative | 4692.1 | 4537 | -2.27 | 4552 |
| minecraft:bone_block | functional | 4692.1 | 4649 | -0.63 | 4659 |
| minecraft:bookshelf | functional | 4692.1 | 4668 | -0.35 | 4679 |
| minecraft:bricks | building | 4692.1 | 4720 | +0.41 | 4726 |
| minecraft:brown_concrete | building | 4692.1 | 4596 | -1.40 | 4609 |
| minecraft:brown_glazed_terracotta | decorative | 4692.1 | 4779 | +1.27 | 4796 |
| minecraft:brown_mushroom_block | decorative | 4692.1 | 4770 | +1.14 | 4776 |
| minecraft:brown_stained_glass | decorative | 4692.1 | 4855 | +2.38 | 4861 |
| minecraft:brown_terracotta | common | 4692.1 | 4712 | +0.29 | 4719 |
| minecraft:brown_wool | decorative | 4692.1 | 4730 | +0.55 | 4743 |
| minecraft:budding_amethyst | decorative | 4692.1 | 4853 | +2.35 | 4865 |
| minecraft:calcite | common | 4692.1 | 4716 | +0.35 | 4724 |
| minecraft:carved_pumpkin | functional | 4692.1 | 4702 | +0.15 | 4707 |
| minecraft:cherry_leaves | decorative | 4692.1 | 4781 | +1.30 | 4789 |
| minecraft:cherry_log | decorative | 4692.1 | 4708 | +0.23 | 4724 |
| minecraft:cherry_planks | decorative | 4692.1 | 4671 | -0.31 | 4688 |
| minecraft:cherry_wood | decorative | 4692.1 | 4722 | +0.44 | 4734 |
| minecraft:chiseled_deepslate | building | 4692.1 | 4551 | -2.06 | 4561 |
| minecraft:chiseled_nether_bricks | building | 4692.1 | 4643 | -0.72 | 4649 |
| minecraft:chiseled_polished_blackstone | building | 4692.1 | 4713 | +0.31 | 4724 |
| minecraft:chiseled_quartz_block | building | 4692.1 | 4690 | -0.03 | 4699 |
| minecraft:chiseled_red_sandstone | building | 4692.1 | 4617 | -1.10 | 4627 |
| minecraft:chiseled_resin_bricks | building | 4692.1 | 4693 | +0.01 | 4706 |
| minecraft:chiseled_sandstone | building | 4692.1 | 4529 | -2.38 | 4536 |
| minecraft:chiseled_stone_bricks | building | 4692.1 | 4735 | +0.63 | 4743 |
| minecraft:chiseled_tuff | building | 4692.1 | 4789 | +1.42 | 4797 |
| minecraft:chiseled_tuff_bricks | building | 4692.1 | 4649 | -0.63 | 4663 |
| minecraft:clay | common | 4692.1 | 4729 | +0.54 | 4739 |
| minecraft:coal_block | valuable | 4692.1 | 4645 | -0.69 | 4660 |
| minecraft:coal_ore | valuable | 4692.1 | 4736 | +0.64 | 4746 |
| minecraft:coarse_dirt | common | 4692.1 | 4690 | -0.03 | 4702 |
| minecraft:cobbled_deepslate | decorative | 4692.1 | 4746 | +0.79 | 4756 |
| minecraft:cobblestone | building | 4692.1 | 4607 | -1.24 | 4614 |
| minecraft:cobweb | hazardous | 4692.1 | 4792 | +1.46 | 4792 |
| minecraft:copper_ore | valuable | 4692.1 | 4600 | -1.35 | 4609 |
| minecraft:cracked_deepslate_bricks | building | 4692.1 | 4696 | +0.06 | 4703 |
| minecraft:cracked_deepslate_tiles | decorative | 4692.1 | 4662 | -0.44 | 4672 |
| minecraft:cracked_nether_bricks | building | 4692.1 | 4583 | -1.59 | 4594 |
| minecraft:cracked_polished_blackstone_bricks | building | 4692.1 | 4784 | +1.34 | 4797 |
| minecraft:cracked_stone_bricks | building | 4692.1 | 4584 | -1.58 | 4595 |
| minecraft:crafting_table | functional | 4692.1 | 4656 | -0.53 | 4665 |
| minecraft:crimson_hyphae | decorative | 4692.1 | 4699 | +0.10 | 4704 |
| minecraft:crimson_planks | decorative | 4692.1 | 4653 | -0.57 | 4658 |
| minecraft:crimson_stem | decorative | 4692.1 | 4592 | -1.46 | 4606 |
| minecraft:crying_obsidian | decorative | 4692.1 | 4647 | -0.66 | 4656 |
| minecraft:cut_red_sandstone | building | 4692.1 | 4565 | -1.86 | 4576 |
| minecraft:cut_sandstone | building | 4692.1 | 4634 | -0.85 | 4645 |
| minecraft:cyan_concrete | building | 4692.1 | 4750 | +0.85 | 4759 |
| minecraft:cyan_glazed_terracotta | decorative | 4692.1 | 4831 | +2.03 | 4844 |
| minecraft:cyan_stained_glass | decorative | 4692.1 | 4806 | +1.67 | 4814 |
| minecraft:cyan_terracotta | common | 4692.1 | 4614 | -1.14 | 4622 |
| minecraft:cyan_wool | decorative | 4692.1 | 4666 | -0.38 | 4681 |
| minecraft:dark_oak_leaves | decorative | 4692.1 | 4677 | -0.22 | 4691 |
| minecraft:dark_oak_log | decorative | 4692.1 | 4672 | -0.29 | 4687 |
| minecraft:dark_oak_planks | decorative | 4692.1 | 4679 | -0.19 | 4688 |
| minecraft:dark_oak_wood | decorative | 4692.1 | 4603 | -1.30 | 4617 |
| minecraft:dark_prismarine | building | 4692.1 | 4733 | +0.60 | 4745 |
| minecraft:dead_brain_coral_block | decorative | 4692.1 | 4675 | -0.25 | 4689 |
| minecraft:dead_bubble_coral_block | decorative | 4692.1 | 4708 | +0.23 | 4716 |
| minecraft:dead_fire_coral_block | decorative | 4692.1 | 4712 | +0.29 | 4723 |
| minecraft:dead_horn_coral_block | decorative | 4692.1 | 4841 | +2.18 | 4858 |
| minecraft:dead_tube_coral_block | decorative | 4692.1 | 4691 | -0.02 | 4704 |
| minecraft:deepslate | common | 4692.1 | 4694 | +0.03 | 4705 |
| minecraft:deepslate_bricks | building | 4692.1 | 4664 | -0.41 | 4678 |
| minecraft:deepslate_coal_ore | valuable | 4692.1 | 4599 | -1.36 | 4611 |
| minecraft:deepslate_copper_ore | valuable | 4692.1 | 4720 | +0.41 | 4734 |
| minecraft:deepslate_diamond_ore | valuable | 4692.1 | 4756 | +0.93 | 4767 |
| minecraft:deepslate_emerald_ore | valuable | 4692.1 | 4696 | +0.06 | 4704 |
| minecraft:deepslate_gold_ore | valuable | 4692.1 | 4735 | +0.63 | 4753 |
| minecraft:deepslate_iron_ore | valuable | 4692.1 | 4676 | -0.24 | 4687 |
| minecraft:deepslate_lapis_ore | valuable | 4692.1 | 4609 | -1.21 | 4623 |
| minecraft:deepslate_redstone_ore | valuable | 4692.1 | 4754 | +0.91 | 4769 |
| minecraft:deepslate_tiles | decorative | 4692.1 | 4681 | -0.16 | 4696 |
| minecraft:diamond_block | valuable | 4692.1 | 4588 | -1.52 | 4600 |
| minecraft:diamond_ore | valuable | 4692.1 | 4693 | +0.01 | 4708 |
| minecraft:diorite | common | 4692.1 | 4768 | +1.11 | 4779 |
| minecraft:dirt | common | 4692.1 | 4744 | +0.76 | 4753 |
| minecraft:dried_kelp_block | functional | 4692.1 | 4623 | -1.01 | 4633 |
| minecraft:dripstone_block | common | 4692.1 | 4745 | +0.77 | 4759 |
| minecraft:emerald_block | valuable | 4692.1 | 4796 | +1.52 | 4808 |
| minecraft:emerald_ore | valuable | 4692.1 | 4809 | +1.71 | 4818 |
| minecraft:end_stone | common | 4692.1 | 4665 | -0.40 | 4675 |
| minecraft:end_stone_bricks | building | 4692.1 | 4802 | +1.61 | 4813 |
| minecraft:flowering_azalea_leaves | decorative | 4692.1 | 4679 | -0.19 | 4687 |
| minecraft:gilded_blackstone | valuable | 4692.1 | 4557 | -1.97 | 4571 |
| minecraft:glass | decorative | 4692.1 | 4696 | +0.06 | 4712 |
| minecraft:glowstone | functional | 4692.1 | 4680 | -0.18 | 4693 |
| minecraft:gold_block | valuable | 4692.1 | 4637 | -0.81 | 4653 |
| minecraft:gold_ore | valuable | 4692.1 | 4701 | +0.13 | 4714 |
| minecraft:granite | common | 4692.1 | 4664 | -0.41 | 4674 |
| minecraft:gray_concrete | building | 4692.1 | 4723 | +0.45 | 4728 |
| minecraft:gray_glazed_terracotta | decorative | 4692.1 | 4597 | -1.39 | 4607 |
| minecraft:gray_stained_glass | decorative | 4692.1 | 4767 | +1.10 | 4777 |
| minecraft:gray_terracotta | common | 4692.1 | 4631 | -0.89 | 4635 |
| minecraft:gray_wool | decorative | 4692.1 | 4804 | +1.64 | 4810 |
| minecraft:green_concrete | building | 4692.1 | 4699 | +0.10 | 4708 |
| minecraft:green_glazed_terracotta | decorative | 4692.1 | 4710 | +0.26 | 4716 |
| minecraft:green_stained_glass | decorative | 4692.1 | 4682 | -0.15 | 4692 |
| minecraft:green_terracotta | common | 4692.1 | 4767 | +1.10 | 4775 |
| minecraft:green_wool | decorative | 4692.1 | 4707 | +0.22 | 4715 |
| minecraft:hay_block | functional | 4692.1 | 4775 | +1.21 | 4792 |
| minecraft:honey_block | functional | 4692.1 | 4758 | +0.96 | 4770 |
| minecraft:honeycomb_block | decorative | 4692.1 | 4775 | +1.21 | 4781 |
| minecraft:infested_chiseled_stone_bricks | infested | 4692.1 | 4581 | -1.62 | 4159 |
| minecraft:infested_cobblestone | infested | 4692.1 | 4619 | -1.07 | 4219 |
| minecraft:infested_cracked_stone_bricks | infested | 4692.1 | 4490 | -2.95 | 4120 |
| minecraft:infested_deepslate | infested | 4692.1 | 4703 | +0.16 | 4314 |
| minecraft:infested_mossy_stone_bricks | infested | 4692.1 | 4789 | +1.42 | 4345 |
| minecraft:infested_stone | infested | 4692.1 | 4702 | +0.15 | 4310 |
| minecraft:infested_stone_bricks | infested | 4692.1 | 4635 | -0.83 | 4220 |
| minecraft:iron_block | valuable | 4692.1 | 4567 | -1.83 | 4584 |
| minecraft:iron_ore | valuable | 4692.1 | 4741 | +0.72 | 4759 |
| minecraft:jack_o_lantern | functional | 4692.1 | 4663 | -0.43 | 4666 |
| minecraft:jungle_leaves | decorative | 4692.1 | 4692 | -0.00 | 4700 |
| minecraft:jungle_log | decorative | 4692.1 | 4685 | -0.10 | 4700 |
| minecraft:jungle_planks | decorative | 4692.1 | 4741 | +0.72 | 4755 |
| minecraft:jungle_wood | decorative | 4692.1 | 4667 | -0.37 | 4675 |
| minecraft:lapis_block | valuable | 4692.1 | 4594 | -1.43 | 4601 |
| minecraft:lapis_ore | valuable | 4692.1 | 4720 | +0.41 | 4736 |
| minecraft:lava | lava | 4692.1 | 4827 | +1.97 | 4654 |
| minecraft:light_blue_concrete | building | 4692.1 | 4693 | +0.01 | 4706 |
| minecraft:light_blue_glazed_terracotta | decorative | 4692.1 | 4833 | +2.06 | 4842 |
| minecraft:light_blue_stained_glass | decorative | 4692.1 | 4661 | -0.45 | 4675 |
| minecraft:light_blue_terracotta | common | 4692.1 | 4795 | +1.50 | 4807 |
| minecraft:light_blue_wool | decorative | 4692.1 | 4774 | +1.20 | 4783 |
| minecraft:light_gray_concrete | building | 4692.1 | 4665 | -0.40 | 4677 |
| minecraft:light_gray_glazed_terracotta | decorative | 4692.1 | 4728 | +0.53 | 4748 |
| minecraft:light_gray_stained_glass | decorative | 4692.1 | 4745 | +0.77 | 4757 |
| minecraft:light_gray_terracotta | common | 4692.1 | 4772 | +1.17 | 4781 |
| minecraft:light_gray_wool | decorative | 4692.1 | 4609 | -1.21 | 4616 |
| minecraft:lime_concrete | building | 4692.1 | 4727 | +0.51 | 4743 |
| minecraft:lime_glazed_terracotta | decorative | 4692.1 | 4695 | +0.04 | 4703 |
| minecraft:lime_stained_glass | decorative | 4692.1 | 4730 | +0.55 | 4741 |
| minecraft:lime_terracotta | common | 4692.1 | 4720 | +0.41 | 4729 |
| minecraft:lime_wool | decorative | 4692.1 | 4704 | +0.17 | 4714 |
| minecraft:magenta_concrete | building | 4692.1 | 4717 | +0.36 | 4724 |
| minecraft:magenta_glazed_terracotta | decorative | 4692.1 | 4650 | -0.62 | 4659 |
| minecraft:magenta_stained_glass | decorative | 4692.1 | 4819 | +1.86 | 4827 |
| minecraft:magenta_terracotta | common | 4692.1 | 4803 | +1.62 | 4812 |
| minecraft:magenta_wool | decorative | 4692.1 | 4697 | +0.07 | 4709 |
| minecraft:magma_block | hazardous | 4692.1 | 4680 | -0.18 | 4680 |
| minecraft:mangrove_leaves | decorative | 4692.1 | 4655 | -0.54 | 4666 |
| minecraft:mangrove_log | decorative | 4692.1 | 4691 | -0.02 | 4700 |
| minecraft:mangrove_planks | decorative | 4692.1 | 4664 | -0.41 | 4674 |
| minecraft:mangrove_roots | decorative | 4692.1 | 4635 | -0.83 | 4650 |
| minecraft:mangrove_wood | decorative | 4692.1 | 4637 | -0.81 | 4646 |
| minecraft:melon | functional | 4692.1 | 4636 | -0.82 | 4642 |
| minecraft:moss_block | common | 4692.1 | 4736 | +0.64 | 4748 |
| minecraft:mossy_cobblestone | building | 4692.1 | 4684 | -0.12 | 4697 |
| minecraft:mossy_stone_bricks | building | 4692.1 | 4660 | -0.47 | 4671 |
| minecraft:mud | common | 4692.1 | 4637 | -0.81 | 4648 |
| minecraft:mud_bricks | building | 4692.1 | 4747 | +0.80 | 4762 |
| minecraft:muddy_mangrove_roots | decorative | 4692.1 | 4812 | +1.75 | 4823 |
| minecraft:mushroom_stem | decorative | 4692.1 | 4704 | +0.17 | 4720 |
| minecraft:nether_bricks | building | 4692.1 | 4753 | +0.89 | 4763 |
| minecraft:nether_gold_ore | valuable | 4692.1 | 4556 | -1.99 | 4572 |
| minecraft:nether_quartz_ore | valuable | 4692.1 | 4536 | -2.28 | 4552 |
| minecraft:nether_wart_block | decorative | 4692.1 | 4767 | +1.10 | 4784 |
| minecraft:netherite_block | valuable | 4692.1 | 4613 | -1.16 | 4625 |
| minecraft:netherrack | common | 4692.1 | 4568 | -1.81 | 4582 |
| minecraft:oak_leaves | decorative | 4692.1 | 4662 | -0.44 | 4673 |
| minecraft:oak_log | decorative | 4692.1 | 4719 | +0.39 | 4727 |
| minecraft:oak_planks | decorative | 4692.1 | 4676 | -0.24 | 4687 |
| minecraft:oak_wood | decorative | 4692.1 | 4577 | -1.68 | 4587 |
| minecraft:obsidian | decorative | 4692.1 | 4740 | +0.70 | 4755 |
| minecraft:ochre_froglight | functional | 4692.1 | 4710 | +0.26 | 4720 |
| minecraft:orange_concrete | building | 4692.1 | 4637 | -0.81 | 4650 |
| minecraft:orange_glazed_terracotta | decorative | 4692.1 | 4592 | -1.46 | 4600 |
| minecraft:orange_stained_glass | decorative | 4692.1 | 4678 | -0.21 | 4686 |
| minecraft:orange_terracotta | common | 4692.1 | 4642 | -0.73 | 4650 |
| minecraft:orange_wool | decorative | 4692.1 | 4673 | -0.28 | 4685 |
| minecraft:oxidized_chiseled_copper | decorative | 4692.1 | 4697 | +0.07 | 4709 |
| minecraft:oxidized_copper | decorative | 4692.1 | 4760 | +0.99 | 4775 |
| minecraft:oxidized_copper_bulb | decorative | 4692.1 | 4643 | -0.72 | 4657 |
| minecraft:oxidized_copper_grate | decorative | 4692.1 | 4784 | +1.34 | 4797 |
| minecraft:oxidized_cut_copper | decorative | 4692.1 | 4695 | +0.04 | 4706 |
| minecraft:packed_ice | common | 4692.1 | 4780 | +1.29 | 4793 |
| minecraft:packed_mud | common | 4692.1 | 4759 | +0.98 | 4771 |
| minecraft:pale_moss_block | decorative | 4692.1 | 4657 | -0.51 | 4668 |
| minecraft:pale_oak_leaves | decorative | 4692.1 | 4641 | -0.75 | 4652 |
| minecraft:pale_oak_log | decorative | 4692.1 | 4701 | +0.13 | 4713 |
| minecraft:pale_oak_planks | decorative | 4692.1 | 4682 | -0.15 | 4688 |
| minecraft:pale_oak_wood | decorative | 4692.1 | 4611 | -1.19 | 4622 |
| minecraft:pearlescent_froglight | functional | 4692.1 | 4674 | -0.26 | 4684 |
| minecraft:pink_concrete | building | 4692.1 | 4767 | +1.10 | 4776 |
| minecraft:pink_glazed_terracotta | decorative | 4692.1 | 4657 | -0.51 | 4671 |
| minecraft:pink_stained_glass | decorative | 4692.1 | 4817 | +1.83 | 4828 |
| minecraft:pink_terracotta | common | 4692.1 | 4832 | +2.05 | 4840 |
| minecraft:pink_wool | decorative | 4692.1 | 4648 | -0.64 | 4653 |
| minecraft:podzol | common | 4692.1 | 4673 | -0.28 | 4686 |
| minecraft:polished_andesite | building | 4692.1 | 4616 | -1.11 | 4631 |
| minecraft:polished_basalt | building | 4692.1 | 4681 | -0.16 | 4697 |
| minecraft:polished_blackstone | building | 4692.1 | 4691 | -0.02 | 4704 |
| minecraft:polished_blackstone_bricks | building | 4692.1 | 4732 | +0.58 | 4745 |
| minecraft:polished_deepslate | building | 4692.1 | 4686 | -0.09 | 4695 |
| minecraft:polished_diorite | building | 4692.1 | 4657 | -0.51 | 4668 |
| minecraft:polished_granite | building | 4692.1 | 4639 | -0.78 | 4651 |
| minecraft:polished_tuff | building | 4692.1 | 4667 | -0.37 | 4676 |
| minecraft:powder_snow | hazardous | 4692.1 | 4599 | -1.36 | 4599 |
| minecraft:prismarine | building | 4692.1 | 4697 | +0.07 | 4706 |
| minecraft:prismarine_bricks | building | 4692.1 | 4713 | +0.31 | 4725 |
| minecraft:pumpkin | functional | 4692.1 | 4801 | +1.59 | 4815 |
| minecraft:purple_concrete | building | 4692.1 | 4613 | -1.16 | 4622 |
| minecraft:purple_glazed_terracotta | decorative | 4692.1 | 4691 | -0.02 | 4702 |
| minecraft:purple_stained_glass | decorative | 4692.1 | 4620 | -1.05 | 4629 |
| minecraft:purple_terracotta | common | 4692.1 | 4663 | -0.43 | 4677 |
| minecraft:purple_wool | decorative | 4692.1 | 4704 | +0.17 | 4719 |
| minecraft:purpur_block | building | 4692.1 | 4612 | -1.17 | 4624 |
| minecraft:purpur_pillar | building | 4692.1 | 4718 | +0.38 | 4726 |
| minecraft:quartz_block | building | 4692.1 | 4617 | -1.10 | 4633 |
| minecraft:quartz_bricks | building | 4692.1 | 4601 | -1.33 | 4616 |
| minecraft:quartz_pillar | building | 4692.1 | 4817 | +1.83 | 4831 |
| minecraft:raw_copper_block | valuable | 4692.1 | 4663 | -0.43 | 4680 |
| minecraft:raw_gold_block | valuable | 4692.1 | 4794 | +1.49 | 4813 |
| minecraft:raw_iron_block | valuable | 4692.1 | 4734 | +0.61 | 4752 |
| minecraft:red_concrete | building | 4692.1 | 4679 | -0.19 | 4695 |
| minecraft:red_glazed_terracotta | decorative | 4692.1 | 4549 | -2.09 | 4566 |
| minecraft:red_mushroom_block | decorative | 4692.1 | 4686 | -0.09 | 4698 |
| minecraft:red_nether_bricks | building | 4692.1 | 4707 | +0.22 | 4724 |
| minecraft:red_sandstone | common | 4692.1 | 4743 | +0.74 | 4754 |
| minecraft:red_stained_glass | decorative | 4692.1 | 4578 | -1.67 | 4587 |
| minecraft:red_terracotta | common | 4692.1 | 4694 | +0.03 | 4703 |
| minecraft:red_wool | decorative | 4692.1 | 4688 | -0.06 | 4695 |
| minecraft:redstone_block | valuable | 4692.1 | 4701 | +0.13 | 4707 |
| minecraft:redstone_ore | valuable | 4692.1 | 4692 | -0.00 | 4701 |
| minecraft:resin_block | decorative | 4692.1 | 4621 | -1.04 | 4633 |
| minecraft:resin_bricks | building | 4692.1 | 4642 | -0.73 | 4658 |
| minecraft:respawn_anchor | decorative | 4692.1 | 4673 | -0.28 | 4684 |
| minecraft:rooted_dirt | common | 4692.1 | 4788 | +1.40 | 4794 |
| minecraft:sandstone | common | 4692.1 | 4733 | +0.60 | 4738 |
| minecraft:sculk | decorative | 4692.1 | 4684 | -0.12 | 4694 |
| minecraft:sea_lantern | functional | 4692.1 | 4772 | +1.17 | 4786 |
| minecraft:shroomlight | functional | 4692.1 | 4804 | +1.64 | 4816 |
| minecraft:slime_block | functional | 4692.1 | 4622 | -1.02 | 4634 |
| minecraft:smooth_basalt | common | 4692.1 | 4607 | -1.24 | 4617 |
| minecraft:smooth_quartz | building | 4692.1 | 4707 | +0.22 | 4714 |
| minecraft:smooth_red_sandstone | building | 4692.1 | 4706 | +0.20 | 4713 |
| minecraft:smooth_sandstone | building | 4692.1 | 4766 | +1.08 | 4788 |
| minecraft:smooth_stone | building | 4692.1 | 4640 | -0.76 | 4653 |
| minecraft:snow_block | common | 4692.1 | 4686 | -0.09 | 4691 |
| minecraft:soul_sand | common | 4692.1 | 4715 | +0.34 | 4725 |
| minecraft:soul_soil | common | 4692.1 | 4822 | +1.90 | 4834 |
| minecraft:spruce_leaves | decorative | 4692.1 | 4677 | -0.22 | 4696 |
| minecraft:spruce_log | decorative | 4692.1 | 4669 | -0.34 | 4679 |
| minecraft:spruce_planks | decorative | 4692.1 | 4563 | -1.89 | 4578 |
| minecraft:spruce_wood | decorative | 4692.1 | 4696 | +0.06 | 4707 |
| minecraft:stone | common | 4692.1 | 4747 | +0.80 | 4761 |
| minecraft:stone_bricks | building | 4692.1 | 4705 | +0.19 | 4721 |
| minecraft:stripped_acacia_log | decorative | 4692.1 | 4626 | -0.97 | 4631 |
| minecraft:stripped_acacia_wood | decorative | 4692.1 | 4730 | +0.55 | 4745 |
| minecraft:stripped_bamboo_block | decorative | 4692.1 | 4579 | -1.65 | 4587 |
| minecraft:stripped_birch_log | decorative | 4692.1 | 4774 | +1.20 | 4782 |
| minecraft:stripped_birch_wood | decorative | 4692.1 | 4860 | +2.46 | 4875 |
| minecraft:stripped_cherry_log | decorative | 4692.1 | 4630 | -0.91 | 4643 |
| minecraft:stripped_cherry_wood | decorative | 4692.1 | 4659 | -0.48 | 4670 |
| minecraft:stripped_crimson_hyphae | decorative | 4692.1 | 4816 | +1.81 | 4829 |
| minecraft:stripped_crimson_stem | decorative | 4692.1 | 4787 | +1.39 | 4798 |
| minecraft:stripped_dark_oak_log | decorative | 4692.1 | 4665 | -0.40 | 4671 |
| minecraft:stripped_dark_oak_wood | decorative | 4692.1 | 4685 | -0.10 | 4693 |
| minecraft:stripped_jungle_log | decorative | 4692.1 | 4715 | +0.34 | 4722 |
| minecraft:stripped_jungle_wood | decorative | 4692.1 | 4659 | -0.48 | 4666 |
| minecraft:stripped_mangrove_log | decorative | 4692.1 | 4590 | -1.49 | 4601 |
| minecraft:stripped_mangrove_wood | decorative | 4692.1 | 4766 | +1.08 | 4774 |
| minecraft:stripped_oak_log | decorative | 4692.1 | 4671 | -0.31 | 4678 |
| minecraft:stripped_oak_wood | decorative | 4692.1 | 4649 | -0.63 | 4661 |
| minecraft:stripped_pale_oak_log | decorative | 4692.1 | 4607 | -1.24 | 4621 |
| minecraft:stripped_pale_oak_wood | decorative | 4692.1 | 4561 | -1.92 | 4569 |
| minecraft:stripped_spruce_log | decorative | 4692.1 | 4824 | +1.93 | 4834 |
| minecraft:stripped_spruce_wood | decorative | 4692.1 | 4703 | +0.16 | 4717 |
| minecraft:stripped_warped_hyphae | decorative | 4692.1 | 4786 | +1.37 | 4796 |
| minecraft:stripped_warped_stem | decorative | 4692.1 | 4673 | -0.28 | 4681 |
| minecraft:terracotta | common | 4692.1 | 4698 | +0.09 | 4708 |
| minecraft:tinted_glass | decorative | 4692.1 | 4615 | -1.13 | 4623 |
| minecraft:tnt | tnt | 4692.1 | 4718 | +0.38 | 4244 |
| minecraft:tuff | common | 4692.1 | 4693 | +0.01 | 4705 |
| minecraft:tuff_bricks | building | 4692.1 | 4540 | -2.22 | 4553 |
| minecraft:verdant_froglight | functional | 4692.1 | 4768 | +1.11 | 4784 |
| minecraft:warped_hyphae | decorative | 4692.1 | 4634 | -0.85 | 4648 |
| minecraft:warped_planks | decorative | 4692.1 | 4718 | +0.38 | 4725 |
| minecraft:warped_stem | decorative | 4692.1 | 4826 | +1.96 | 4836 |
| minecraft:warped_wart_block | decorative | 4692.1 | 4681 | -0.16 | 4696 |
| minecraft:water | water | 4692.1 | 4686 | -0.09 | 4575 |
| minecraft:waxed_chiseled_copper | decorative | 4692.1 | 4637 | -0.81 | 4651 |
| minecraft:waxed_copper_block | decorative | 4692.1 | 4633 | -0.86 | 4645 |
| minecraft:waxed_copper_bulb | decorative | 4692.1 | 4731 | +0.57 | 4747 |
| minecraft:waxed_copper_grate | decorative | 4692.1 | 4791 | +1.45 | 4800 |
| minecraft:waxed_cut_copper | decorative | 4692.1 | 4717 | +0.36 | 4736 |
| minecraft:waxed_exposed_chiseled_copper | decorative | 4692.1 | 4804 | +1.64 | 4814 |
| minecraft:waxed_exposed_copper | decorative | 4692.1 | 4750 | +0.85 | 4761 |
| minecraft:waxed_exposed_copper_bulb | decorative | 4692.1 | 4777 | +1.24 | 4787 |
| minecraft:waxed_exposed_copper_grate | decorative | 4692.1 | 4776 | +1.23 | 4790 |
| minecraft:waxed_exposed_cut_copper | decorative | 4692.1 | 4703 | +0.16 | 4717 |
| minecraft:waxed_oxidized_chiseled_copper | decorative | 4692.1 | 4661 | -0.45 | 4674 |
| minecraft:waxed_oxidized_copper | decorative | 4692.1 | 4666 | -0.38 | 4682 |
| minecraft:waxed_oxidized_copper_bulb | decorative | 4692.1 | 4552 | -2.05 | 4565 |
| minecraft:waxed_oxidized_copper_grate | decorative | 4692.1 | 4744 | +0.76 | 4759 |
| minecraft:waxed_oxidized_cut_copper | decorative | 4692.1 | 4708 | +0.23 | 4723 |
| minecraft:waxed_weathered_chiseled_copper | decorative | 4692.1 | 4581 | -1.62 | 4594 |
| minecraft:waxed_weathered_copper | decorative | 4692.1 | 4749 | +0.83 | 4765 |
| minecraft:waxed_weathered_copper_bulb | decorative | 4692.1 | 4673 | -0.28 | 4683 |
| minecraft:waxed_weathered_copper_grate | decorative | 4692.1 | 4827 | +1.97 | 4834 |
| minecraft:waxed_weathered_cut_copper | decorative | 4692.1 | 4564 | -1.87 | 4577 |
| minecraft:wet_sponge | functional | 4692.1 | 4687 | -0.07 | 4706 |
| minecraft:white_concrete | building | 4692.1 | 4652 | -0.59 | 4666 |
| minecraft:white_glazed_terracotta | decorative | 4692.1 | 4647 | -0.66 | 4662 |
| minecraft:white_stained_glass | decorative | 4692.1 | 4573 | -1.74 | 4585 |
| minecraft:white_terracotta | common | 4692.1 | 4708 | +0.23 | 4717 |
| minecraft:white_wool | decorative | 4692.1 | 4700 | +0.12 | 4711 |
| minecraft:yellow_concrete | building | 4692.1 | 4634 | -0.85 | 4646 |
| minecraft:yellow_glazed_terracotta | decorative | 4692.1 | 4737 | +0.66 | 4753 |
| minecraft:yellow_stained_glass | decorative | 4692.1 | 4713 | +0.31 | 4721 |
| minecraft:yellow_terracotta | common | 4692.1 | 4721 | +0.42 | 4725 |
| minecraft:yellow_wool | decorative | 4692.1 | 4776 | +1.23 | 4786 |

</details>

## Minecraft 26.3

```
version 26.3: 357 materials, 1600000 chunk selections over 10 seeds
expected per material 0.2801%
chi-square 370.5 for 356 degrees of freedom (z 0.54)
largest single-material deviation 2.76 standard deviations
moved by adjacency 3453 (0.2158%)
minecraft:tnt                drawn 0.2836% final 0.2540%
minecraft:water              drawn 0.2773% final 0.2716%
minecraft:lava               drawn 0.2789% final 0.2692%
minecraft:air                drawn 0.2769% final 0.2706%
minecraft:diamond_block      drawn 0.2788% final 0.2796%
minecraft:ancient_debris     drawn 0.2789% final 0.2795%
minecraft:stone              drawn 0.2744% final 0.2754%
minecraft:oak_planks         drawn 0.2821% final 0.2823%
```

Before the safety rules (the draw) and after them (the final chunk material), each over 1,600,000 chunk selections:

| material | expected | drawn | after safety rules | previous implementation (classic) |
|---|---|---|---|---|
| minecraft:tnt | 0.2801% | 0.2836% | 0.2540% | 2.01% |
| minecraft:water | 0.2801% | 0.2773% | 0.2716% | 2.22% |
| minecraft:lava | 0.2801% | 0.2789% | 0.2692% | 2.07% |
| minecraft:air | 0.2801% | 0.2769% | 0.2706% | 2.32% |
| minecraft:diamond_block | 0.2801% | 0.2788% | 0.2796% | about 0.41% (its category share divided by its size) |
| minecraft:ancient_debris | 0.2801% | 0.2789% | 0.2795% | about 0.41% (its category share divided by its size) |
| minecraft:stone | 0.2801% | 0.2744% | 0.2754% | about 0.43% (its category share divided by its size) |
| minecraft:oak_planks | 0.2801% | 0.2821% | 0.2823% | about 0.10% (its category share divided by its size) |
| minecraft:cobblestone | 0.2801% | 0.2869% | 0.2873% | about 0.28% (its category share divided by its size) |
| minecraft:white_wool | 0.2801% | 0.2823% | 0.2826% | about 0.10% (its category share divided by its size) |

Previous implementation, share of all chunks by category (classic preset, drawn / final):

| category | drawn | final |
|---|---|---|
| common | 21.33% | 22.18% |
| building | 19.91% | 20.69% |
| decorative | 19.83% | 20.58% |
| valuable | 13.17% | 13.69% |
| functional | 10.04% | 10.47% |
| gravity | 0.00% | 0.00% |
| hazardous | 1.51% | 1.51% |
| infested | 2.82% | 2.26% |
| water | 2.82% | 2.22% |
| lava | 2.90% | 2.07% |
| void | 2.88% | 2.32% |
| tnt | 2.80% | 2.01% |

The previous pool had 398 blocks including 19 falling ones, drawn through category weights and regional weights, so one special block was about eight times as likely as one ordinary block. Now every one of the 357 blocks is drawn with 0.2801%.

Final share by category (this is only the number of blocks in the category, not a weight):

| category | blocks | final share |
|---|---|---|
| building | 70 | 19.62% |
| common | 45 | 12.63% |
| decorative | 179 | 50.29% |
| functional | 18 | 5.05% |
| hazardous | 3 | 0.83% |
| infested | 7 | 1.79% |
| lava | 1 | 0.27% |
| tnt | 1 | 0.25% |
| valuable | 31 | 8.72% |
| void | 1 | 0.27% |
| water | 1 | 0.27% |

<details><summary>Every block: expected, drawn, deviation, final</summary>

| block | category | expected | drawn | z | final |
|---|---|---|---|---|---|
| minecraft:acacia_leaves | decorative | 4481.8 | 4561 | +1.18 | 4573 |
| minecraft:acacia_log | decorative | 4481.8 | 4511 | +0.44 | 4516 |
| minecraft:acacia_planks | decorative | 4481.8 | 4439 | -0.64 | 4446 |
| minecraft:acacia_wood | decorative | 4481.8 | 4530 | +0.72 | 4541 |
| minecraft:air | void | 4481.8 | 4431 | -0.76 | 4329 |
| minecraft:amethyst_block | decorative | 4481.8 | 4297 | -2.76 | 4305 |
| minecraft:ancient_debris | valuable | 4481.8 | 4462 | -0.30 | 4472 |
| minecraft:andesite | common | 4481.8 | 4531 | +0.74 | 4539 |
| minecraft:azalea_leaves | decorative | 4481.8 | 4608 | +1.89 | 4622 |
| minecraft:bamboo_block | decorative | 4481.8 | 4377 | -1.57 | 4385 |
| minecraft:bamboo_mosaic | decorative | 4481.8 | 4416 | -0.98 | 4423 |
| minecraft:bamboo_planks | decorative | 4481.8 | 4388 | -1.40 | 4400 |
| minecraft:basalt | common | 4481.8 | 4582 | +1.50 | 4592 |
| minecraft:birch_leaves | decorative | 4481.8 | 4510 | +0.42 | 4524 |
| minecraft:birch_log | decorative | 4481.8 | 4486 | +0.06 | 4492 |
| minecraft:birch_planks | decorative | 4481.8 | 4388 | -1.40 | 4400 |
| minecraft:birch_wood | decorative | 4481.8 | 4527 | +0.68 | 4533 |
| minecraft:black_concrete | building | 4481.8 | 4464 | -0.27 | 4473 |
| minecraft:black_glazed_terracotta | decorative | 4481.8 | 4514 | +0.48 | 4524 |
| minecraft:black_stained_glass | decorative | 4481.8 | 4510 | +0.42 | 4517 |
| minecraft:black_terracotta | common | 4481.8 | 4422 | -0.89 | 4434 |
| minecraft:black_wool | decorative | 4481.8 | 4517 | +0.53 | 4526 |
| minecraft:blackstone | common | 4481.8 | 4518 | +0.54 | 4525 |
| minecraft:blue_concrete | building | 4481.8 | 4455 | -0.40 | 4463 |
| minecraft:blue_glazed_terracotta | decorative | 4481.8 | 4531 | +0.74 | 4539 |
| minecraft:blue_ice | common | 4481.8 | 4511 | +0.44 | 4519 |
| minecraft:blue_stained_glass | decorative | 4481.8 | 4575 | +1.39 | 4587 |
| minecraft:blue_terracotta | common | 4481.8 | 4439 | -0.64 | 4450 |
| minecraft:blue_wool | decorative | 4481.8 | 4494 | +0.18 | 4504 |
| minecraft:bone_block | functional | 4481.8 | 4383 | -1.48 | 4393 |
| minecraft:bookshelf | functional | 4481.8 | 4349 | -1.99 | 4358 |
| minecraft:bricks | building | 4481.8 | 4412 | -1.04 | 4421 |
| minecraft:brown_concrete | building | 4481.8 | 4500 | +0.27 | 4508 |
| minecraft:brown_glazed_terracotta | decorative | 4481.8 | 4481 | -0.01 | 4490 |
| minecraft:brown_mushroom_block | decorative | 4481.8 | 4508 | +0.39 | 4520 |
| minecraft:brown_stained_glass | decorative | 4481.8 | 4522 | +0.60 | 4529 |
| minecraft:brown_terracotta | common | 4481.8 | 4566 | +1.26 | 4573 |
| minecraft:brown_wool | decorative | 4481.8 | 4595 | +1.69 | 4605 |
| minecraft:budding_amethyst | decorative | 4481.8 | 4547 | +0.98 | 4554 |
| minecraft:calcite | common | 4481.8 | 4550 | +1.02 | 4561 |
| minecraft:carved_pumpkin | functional | 4481.8 | 4534 | +0.78 | 4541 |
| minecraft:cherry_leaves | decorative | 4481.8 | 4561 | +1.18 | 4568 |
| minecraft:cherry_log | decorative | 4481.8 | 4486 | +0.06 | 4493 |
| minecraft:cherry_planks | decorative | 4481.8 | 4556 | +1.11 | 4560 |
| minecraft:cherry_wood | decorative | 4481.8 | 4505 | +0.35 | 4515 |
| minecraft:chiseled_cinnabar | building | 4481.8 | 4501 | +0.29 | 4513 |
| minecraft:chiseled_deepslate | building | 4481.8 | 4484 | +0.03 | 4497 |
| minecraft:chiseled_nether_bricks | building | 4481.8 | 4321 | -2.41 | 4336 |
| minecraft:chiseled_polished_blackstone | building | 4481.8 | 4416 | -0.98 | 4425 |
| minecraft:chiseled_quartz_block | building | 4481.8 | 4542 | +0.90 | 4550 |
| minecraft:chiseled_red_sandstone | building | 4481.8 | 4444 | -0.57 | 4457 |
| minecraft:chiseled_resin_bricks | building | 4481.8 | 4501 | +0.29 | 4508 |
| minecraft:chiseled_sandstone | building | 4481.8 | 4408 | -1.10 | 4414 |
| minecraft:chiseled_stone_bricks | building | 4481.8 | 4368 | -1.70 | 4377 |
| minecraft:chiseled_sulfur | building | 4481.8 | 4433 | -0.73 | 4439 |
| minecraft:chiseled_tuff | building | 4481.8 | 4578 | +1.44 | 4593 |
| minecraft:chiseled_tuff_bricks | building | 4481.8 | 4505 | +0.35 | 4515 |
| minecraft:cinnabar | decorative | 4481.8 | 4536 | +0.81 | 4550 |
| minecraft:cinnabar_bricks | building | 4481.8 | 4451 | -0.46 | 4455 |
| minecraft:clay | common | 4481.8 | 4404 | -1.16 | 4423 |
| minecraft:coal_block | valuable | 4481.8 | 4564 | +1.23 | 4570 |
| minecraft:coal_ore | valuable | 4481.8 | 4495 | +0.20 | 4506 |
| minecraft:coarse_dirt | common | 4481.8 | 4485 | +0.05 | 4494 |
| minecraft:cobbled_deepslate | decorative | 4481.8 | 4431 | -0.76 | 4443 |
| minecraft:cobblestone | building | 4481.8 | 4590 | +1.62 | 4596 |
| minecraft:cobweb | hazardous | 4481.8 | 4402 | -1.19 | 4402 |
| minecraft:copper_ore | valuable | 4481.8 | 4453 | -0.43 | 4459 |
| minecraft:cracked_deepslate_bricks | building | 4481.8 | 4469 | -0.19 | 4471 |
| minecraft:cracked_deepslate_tiles | decorative | 4481.8 | 4356 | -1.88 | 4364 |
| minecraft:cracked_nether_bricks | building | 4481.8 | 4619 | +2.05 | 4629 |
| minecraft:cracked_polished_blackstone_bricks | building | 4481.8 | 4317 | -2.47 | 4331 |
| minecraft:cracked_stone_bricks | building | 4481.8 | 4477 | -0.07 | 4491 |
| minecraft:crafting_table | functional | 4481.8 | 4485 | +0.05 | 4496 |
| minecraft:crimson_hyphae | decorative | 4481.8 | 4435 | -0.70 | 4446 |
| minecraft:crimson_planks | decorative | 4481.8 | 4481 | -0.01 | 4485 |
| minecraft:crimson_stem | decorative | 4481.8 | 4361 | -1.81 | 4371 |
| minecraft:crying_obsidian | decorative | 4481.8 | 4374 | -1.61 | 4385 |
| minecraft:cut_red_sandstone | building | 4481.8 | 4426 | -0.83 | 4441 |
| minecraft:cut_sandstone | building | 4481.8 | 4443 | -0.58 | 4450 |
| minecraft:cyan_concrete | building | 4481.8 | 4603 | +1.81 | 4614 |
| minecraft:cyan_glazed_terracotta | decorative | 4481.8 | 4609 | +1.90 | 4621 |
| minecraft:cyan_stained_glass | decorative | 4481.8 | 4469 | -0.19 | 4474 |
| minecraft:cyan_terracotta | common | 4481.8 | 4462 | -0.30 | 4473 |
| minecraft:cyan_wool | decorative | 4481.8 | 4482 | +0.00 | 4491 |
| minecraft:dark_oak_leaves | decorative | 4481.8 | 4426 | -0.83 | 4436 |
| minecraft:dark_oak_log | decorative | 4481.8 | 4457 | -0.37 | 4470 |
| minecraft:dark_oak_planks | decorative | 4481.8 | 4458 | -0.36 | 4469 |
| minecraft:dark_oak_wood | decorative | 4481.8 | 4430 | -0.77 | 4444 |
| minecraft:dark_prismarine | building | 4481.8 | 4510 | +0.42 | 4519 |
| minecraft:dead_brain_coral_block | decorative | 4481.8 | 4478 | -0.06 | 4492 |
| minecraft:dead_bubble_coral_block | decorative | 4481.8 | 4476 | -0.09 | 4485 |
| minecraft:dead_fire_coral_block | decorative | 4481.8 | 4496 | +0.21 | 4509 |
| minecraft:dead_horn_coral_block | decorative | 4481.8 | 4656 | +2.61 | 4670 |
| minecraft:dead_tube_coral_block | decorative | 4481.8 | 4484 | +0.03 | 4496 |
| minecraft:deepslate | common | 4481.8 | 4489 | +0.11 | 4500 |
| minecraft:deepslate_bricks | building | 4481.8 | 4511 | +0.44 | 4525 |
| minecraft:deepslate_coal_ore | valuable | 4481.8 | 4317 | -2.47 | 4327 |
| minecraft:deepslate_copper_ore | valuable | 4481.8 | 4497 | +0.23 | 4510 |
| minecraft:deepslate_diamond_ore | valuable | 4481.8 | 4558 | +1.14 | 4563 |
| minecraft:deepslate_emerald_ore | valuable | 4481.8 | 4472 | -0.15 | 4480 |
| minecraft:deepslate_gold_ore | valuable | 4481.8 | 4509 | +0.41 | 4528 |
| minecraft:deepslate_iron_ore | valuable | 4481.8 | 4488 | +0.09 | 4503 |
| minecraft:deepslate_lapis_ore | valuable | 4481.8 | 4502 | +0.30 | 4509 |
| minecraft:deepslate_redstone_ore | valuable | 4481.8 | 4436 | -0.68 | 4448 |
| minecraft:deepslate_tiles | decorative | 4481.8 | 4475 | -0.10 | 4485 |
| minecraft:diamond_block | valuable | 4481.8 | 4461 | -0.31 | 4473 |
| minecraft:diamond_ore | valuable | 4481.8 | 4410 | -1.07 | 4422 |
| minecraft:diorite | common | 4481.8 | 4465 | -0.25 | 4477 |
| minecraft:dirt | common | 4481.8 | 4600 | +1.77 | 4611 |
| minecraft:dried_kelp_block | functional | 4481.8 | 4503 | +0.32 | 4516 |
| minecraft:dripstone_block | common | 4481.8 | 4437 | -0.67 | 4447 |
| minecraft:emerald_block | valuable | 4481.8 | 4504 | +0.33 | 4517 |
| minecraft:emerald_ore | valuable | 4481.8 | 4614 | +1.98 | 4623 |
| minecraft:end_stone | common | 4481.8 | 4601 | +1.78 | 4616 |
| minecraft:end_stone_bricks | building | 4481.8 | 4435 | -0.70 | 4438 |
| minecraft:flowering_azalea_leaves | decorative | 4481.8 | 4590 | +1.62 | 4598 |
| minecraft:gilded_blackstone | valuable | 4481.8 | 4474 | -0.12 | 4488 |
| minecraft:glass | decorative | 4481.8 | 4421 | -0.91 | 4434 |
| minecraft:glowstone | functional | 4481.8 | 4428 | -0.80 | 4435 |
| minecraft:gold_block | valuable | 4481.8 | 4444 | -0.57 | 4455 |
| minecraft:gold_ore | valuable | 4481.8 | 4478 | -0.06 | 4489 |
| minecraft:granite | common | 4481.8 | 4461 | -0.31 | 4474 |
| minecraft:gray_concrete | building | 4481.8 | 4489 | +0.11 | 4505 |
| minecraft:gray_glazed_terracotta | decorative | 4481.8 | 4403 | -1.18 | 4412 |
| minecraft:gray_stained_glass | decorative | 4481.8 | 4486 | +0.06 | 4499 |
| minecraft:gray_terracotta | common | 4481.8 | 4457 | -0.37 | 4466 |
| minecraft:gray_wool | decorative | 4481.8 | 4457 | -0.37 | 4469 |
| minecraft:green_concrete | building | 4481.8 | 4552 | +1.05 | 4556 |
| minecraft:green_glazed_terracotta | decorative | 4481.8 | 4593 | +1.66 | 4606 |
| minecraft:green_stained_glass | decorative | 4481.8 | 4435 | -0.70 | 4446 |
| minecraft:green_terracotta | common | 4481.8 | 4545 | +0.95 | 4554 |
| minecraft:green_wool | decorative | 4481.8 | 4435 | -0.70 | 4445 |
| minecraft:hay_block | functional | 4481.8 | 4551 | +1.04 | 4559 |
| minecraft:honey_block | functional | 4481.8 | 4497 | +0.23 | 4504 |
| minecraft:honeycomb_block | decorative | 4481.8 | 4553 | +1.07 | 4566 |
| minecraft:infested_chiseled_stone_bricks | infested | 4481.8 | 4543 | +0.92 | 4163 |
| minecraft:infested_cobblestone | infested | 4481.8 | 4552 | +1.05 | 4185 |
| minecraft:infested_cracked_stone_bricks | infested | 4481.8 | 4425 | -0.85 | 4028 |
| minecraft:infested_deepslate | infested | 4481.8 | 4376 | -1.58 | 4010 |
| minecraft:infested_mossy_stone_bricks | infested | 4481.8 | 4368 | -1.70 | 4009 |
| minecraft:infested_stone | infested | 4481.8 | 4467 | -0.22 | 4125 |
| minecraft:infested_stone_bricks | infested | 4481.8 | 4479 | -0.04 | 4059 |
| minecraft:iron_block | valuable | 4481.8 | 4548 | +0.99 | 4563 |
| minecraft:iron_ore | valuable | 4481.8 | 4437 | -0.67 | 4450 |
| minecraft:jack_o_lantern | functional | 4481.8 | 4405 | -1.15 | 4413 |
| minecraft:jungle_leaves | decorative | 4481.8 | 4421 | -0.91 | 4435 |
| minecraft:jungle_log | decorative | 4481.8 | 4490 | +0.12 | 4502 |
| minecraft:jungle_planks | decorative | 4481.8 | 4515 | +0.50 | 4523 |
| minecraft:jungle_wood | decorative | 4481.8 | 4510 | +0.42 | 4521 |
| minecraft:lapis_block | valuable | 4481.8 | 4413 | -1.03 | 4425 |
| minecraft:lapis_ore | valuable | 4481.8 | 4513 | +0.47 | 4523 |
| minecraft:lava | lava | 4481.8 | 4463 | -0.28 | 4307 |
| minecraft:light_blue_concrete | building | 4481.8 | 4401 | -1.21 | 4405 |
| minecraft:light_blue_glazed_terracotta | decorative | 4481.8 | 4515 | +0.50 | 4525 |
| minecraft:light_blue_stained_glass | decorative | 4481.8 | 4631 | +2.23 | 4641 |
| minecraft:light_blue_terracotta | common | 4481.8 | 4458 | -0.36 | 4470 |
| minecraft:light_blue_wool | decorative | 4481.8 | 4623 | +2.11 | 4631 |
| minecraft:light_gray_concrete | building | 4481.8 | 4477 | -0.07 | 4490 |
| minecraft:light_gray_glazed_terracotta | decorative | 4481.8 | 4520 | +0.57 | 4526 |
| minecraft:light_gray_stained_glass | decorative | 4481.8 | 4626 | +2.16 | 4637 |
| minecraft:light_gray_terracotta | common | 4481.8 | 4433 | -0.73 | 4447 |
| minecraft:light_gray_wool | decorative | 4481.8 | 4497 | +0.23 | 4510 |
| minecraft:lime_concrete | building | 4481.8 | 4548 | +0.99 | 4558 |
| minecraft:lime_glazed_terracotta | decorative | 4481.8 | 4500 | +0.27 | 4507 |
| minecraft:lime_stained_glass | decorative | 4481.8 | 4495 | +0.20 | 4504 |
| minecraft:lime_terracotta | common | 4481.8 | 4422 | -0.89 | 4436 |
| minecraft:lime_wool | decorative | 4481.8 | 4574 | +1.38 | 4582 |
| minecraft:magenta_concrete | building | 4481.8 | 4493 | +0.17 | 4501 |
| minecraft:magenta_glazed_terracotta | decorative | 4481.8 | 4488 | +0.09 | 4492 |
| minecraft:magenta_stained_glass | decorative | 4481.8 | 4490 | +0.12 | 4498 |
| minecraft:magenta_terracotta | common | 4481.8 | 4556 | +1.11 | 4570 |
| minecraft:magenta_wool | decorative | 4481.8 | 4485 | +0.05 | 4493 |
| minecraft:magma_block | hazardous | 4481.8 | 4474 | -0.12 | 4474 |
| minecraft:mangrove_leaves | decorative | 4481.8 | 4598 | +1.74 | 4605 |
| minecraft:mangrove_log | decorative | 4481.8 | 4577 | +1.42 | 4582 |
| minecraft:mangrove_planks | decorative | 4481.8 | 4496 | +0.21 | 4509 |
| minecraft:mangrove_roots | decorative | 4481.8 | 4428 | -0.80 | 4439 |
| minecraft:mangrove_wood | decorative | 4481.8 | 4444 | -0.57 | 4460 |
| minecraft:melon | functional | 4481.8 | 4484 | +0.03 | 4490 |
| minecraft:moss_block | common | 4481.8 | 4459 | -0.34 | 4465 |
| minecraft:mossy_cobblestone | building | 4481.8 | 4479 | -0.04 | 4493 |
| minecraft:mossy_stone_bricks | building | 4481.8 | 4373 | -1.63 | 4385 |
| minecraft:mud | common | 4481.8 | 4424 | -0.86 | 4431 |
| minecraft:mud_bricks | building | 4481.8 | 4529 | +0.71 | 4541 |
| minecraft:muddy_mangrove_roots | decorative | 4481.8 | 4505 | +0.35 | 4513 |
| minecraft:mushroom_stem | decorative | 4481.8 | 4440 | -0.63 | 4451 |
| minecraft:nether_bricks | building | 4481.8 | 4430 | -0.77 | 4438 |
| minecraft:nether_gold_ore | valuable | 4481.8 | 4539 | +0.86 | 4550 |
| minecraft:nether_quartz_ore | valuable | 4481.8 | 4510 | +0.42 | 4517 |
| minecraft:nether_wart_block | decorative | 4481.8 | 4485 | +0.05 | 4497 |
| minecraft:netherite_block | valuable | 4481.8 | 4597 | +1.72 | 4603 |
| minecraft:netherrack | common | 4481.8 | 4423 | -0.88 | 4432 |
| minecraft:oak_leaves | decorative | 4481.8 | 4330 | -2.27 | 4340 |
| minecraft:oak_log | decorative | 4481.8 | 4444 | -0.57 | 4463 |
| minecraft:oak_planks | decorative | 4481.8 | 4513 | +0.47 | 4517 |
| minecraft:oak_wood | decorative | 4481.8 | 4384 | -1.46 | 4394 |
| minecraft:obsidian | decorative | 4481.8 | 4398 | -1.25 | 4412 |
| minecraft:ochre_froglight | functional | 4481.8 | 4455 | -0.40 | 4466 |
| minecraft:orange_concrete | building | 4481.8 | 4533 | +0.77 | 4547 |
| minecraft:orange_glazed_terracotta | decorative | 4481.8 | 4420 | -0.92 | 4432 |
| minecraft:orange_poplar_leaves | decorative | 4481.8 | 4387 | -1.42 | 4394 |
| minecraft:orange_stained_glass | decorative | 4481.8 | 4518 | +0.54 | 4529 |
| minecraft:orange_terracotta | common | 4481.8 | 4511 | +0.44 | 4518 |
| minecraft:orange_wool | decorative | 4481.8 | 4453 | -0.43 | 4458 |
| minecraft:oxidized_chiseled_copper | decorative | 4481.8 | 4343 | -2.08 | 4358 |
| minecraft:oxidized_copper | decorative | 4481.8 | 4452 | -0.45 | 4460 |
| minecraft:oxidized_copper_bulb | decorative | 4481.8 | 4472 | -0.15 | 4479 |
| minecraft:oxidized_copper_grate | decorative | 4481.8 | 4486 | +0.06 | 4495 |
| minecraft:oxidized_cut_copper | decorative | 4481.8 | 4424 | -0.86 | 4437 |
| minecraft:packed_ice | common | 4481.8 | 4482 | +0.00 | 4493 |
| minecraft:packed_mud | common | 4481.8 | 4595 | +1.69 | 4603 |
| minecraft:pale_moss_block | decorative | 4481.8 | 4466 | -0.24 | 4476 |
| minecraft:pale_oak_leaves | decorative | 4481.8 | 4481 | -0.01 | 4488 |
| minecraft:pale_oak_log | decorative | 4481.8 | 4553 | +1.07 | 4558 |
| minecraft:pale_oak_planks | decorative | 4481.8 | 4529 | +0.71 | 4548 |
| minecraft:pale_oak_wood | decorative | 4481.8 | 4550 | +1.02 | 4561 |
| minecraft:pearlescent_froglight | functional | 4481.8 | 4382 | -1.49 | 4392 |
| minecraft:pink_concrete | building | 4481.8 | 4468 | -0.21 | 4478 |
| minecraft:pink_glazed_terracotta | decorative | 4481.8 | 4520 | +0.57 | 4528 |
| minecraft:pink_stained_glass | decorative | 4481.8 | 4487 | +0.08 | 4494 |
| minecraft:pink_terracotta | common | 4481.8 | 4391 | -1.36 | 4402 |
| minecraft:pink_wool | decorative | 4481.8 | 4478 | -0.06 | 4486 |
| minecraft:podzol | common | 4481.8 | 4531 | +0.74 | 4540 |
| minecraft:polished_andesite | building | 4481.8 | 4456 | -0.39 | 4470 |
| minecraft:polished_basalt | building | 4481.8 | 4597 | +1.72 | 4605 |
| minecraft:polished_blackstone | building | 4481.8 | 4622 | +2.10 | 4642 |
| minecraft:polished_blackstone_bricks | building | 4481.8 | 4462 | -0.30 | 4469 |
| minecraft:polished_cinnabar | building | 4481.8 | 4428 | -0.80 | 4436 |
| minecraft:polished_deepslate | building | 4481.8 | 4449 | -0.49 | 4463 |
| minecraft:polished_diorite | building | 4481.8 | 4445 | -0.55 | 4454 |
| minecraft:polished_granite | building | 4481.8 | 4547 | +0.98 | 4553 |
| minecraft:polished_sulfur | building | 4481.8 | 4439 | -0.64 | 4447 |
| minecraft:polished_tuff | building | 4481.8 | 4499 | +0.26 | 4505 |
| minecraft:poplar_log | decorative | 4481.8 | 4455 | -0.40 | 4464 |
| minecraft:poplar_planks | decorative | 4481.8 | 4449 | -0.49 | 4460 |
| minecraft:poplar_wood | decorative | 4481.8 | 4414 | -1.01 | 4420 |
| minecraft:powder_snow | hazardous | 4481.8 | 4459 | -0.34 | 4459 |
| minecraft:prismarine | building | 4481.8 | 4448 | -0.51 | 4453 |
| minecraft:prismarine_bricks | building | 4481.8 | 4438 | -0.66 | 4443 |
| minecraft:pumpkin | functional | 4481.8 | 4542 | +0.90 | 4550 |
| minecraft:purple_concrete | building | 4481.8 | 4575 | +1.39 | 4585 |
| minecraft:purple_glazed_terracotta | decorative | 4481.8 | 4375 | -1.60 | 4383 |
| minecraft:purple_stained_glass | decorative | 4481.8 | 4500 | +0.27 | 4507 |
| minecraft:purple_terracotta | common | 4481.8 | 4412 | -1.04 | 4428 |
| minecraft:purple_wool | decorative | 4481.8 | 4449 | -0.49 | 4459 |
| minecraft:purpur_block | building | 4481.8 | 4504 | +0.33 | 4518 |
| minecraft:purpur_pillar | building | 4481.8 | 4374 | -1.61 | 4387 |
| minecraft:quartz_block | building | 4481.8 | 4592 | +1.65 | 4595 |
| minecraft:quartz_bricks | building | 4481.8 | 4367 | -1.72 | 4379 |
| minecraft:quartz_pillar | building | 4481.8 | 4348 | -2.00 | 4370 |
| minecraft:raw_copper_block | valuable | 4481.8 | 4586 | +1.56 | 4601 |
| minecraft:raw_gold_block | valuable | 4481.8 | 4505 | +0.35 | 4517 |
| minecraft:raw_iron_block | valuable | 4481.8 | 4544 | +0.93 | 4558 |
| minecraft:red_concrete | building | 4481.8 | 4528 | +0.69 | 4542 |
| minecraft:red_glazed_terracotta | decorative | 4481.8 | 4521 | +0.59 | 4533 |
| minecraft:red_mushroom_block | decorative | 4481.8 | 4351 | -1.96 | 4370 |
| minecraft:red_nether_bricks | building | 4481.8 | 4459 | -0.34 | 4469 |
| minecraft:red_poplar_leaves | decorative | 4481.8 | 4471 | -0.16 | 4482 |
| minecraft:red_sandstone | common | 4481.8 | 4519 | +0.56 | 4529 |
| minecraft:red_stained_glass | decorative | 4481.8 | 4442 | -0.60 | 4453 |
| minecraft:red_terracotta | common | 4481.8 | 4387 | -1.42 | 4395 |
| minecraft:red_wool | decorative | 4481.8 | 4522 | +0.60 | 4531 |
| minecraft:redstone_block | valuable | 4481.8 | 4478 | -0.06 | 4485 |
| minecraft:redstone_ore | valuable | 4481.8 | 4444 | -0.57 | 4449 |
| minecraft:resin_block | decorative | 4481.8 | 4527 | +0.68 | 4532 |
| minecraft:resin_bricks | building | 4481.8 | 4387 | -1.42 | 4396 |
| minecraft:respawn_anchor | decorative | 4481.8 | 4430 | -0.77 | 4441 |
| minecraft:rooted_dirt | common | 4481.8 | 4482 | +0.00 | 4499 |
| minecraft:sandstone | common | 4481.8 | 4581 | +1.48 | 4586 |
| minecraft:sculk | decorative | 4481.8 | 4533 | +0.77 | 4543 |
| minecraft:sea_lantern | functional | 4481.8 | 4405 | -1.15 | 4409 |
| minecraft:shroomlight | functional | 4481.8 | 4593 | +1.66 | 4604 |
| minecraft:slime_block | functional | 4481.8 | 4584 | +1.53 | 4591 |
| minecraft:smooth_basalt | common | 4481.8 | 4453 | -0.43 | 4464 |
| minecraft:smooth_quartz | building | 4481.8 | 4439 | -0.64 | 4449 |
| minecraft:smooth_red_sandstone | building | 4481.8 | 4442 | -0.60 | 4456 |
| minecraft:smooth_sandstone | building | 4481.8 | 4536 | +0.81 | 4543 |
| minecraft:smooth_stone | building | 4481.8 | 4463 | -0.28 | 4471 |
| minecraft:snow_block | common | 4481.8 | 4491 | +0.14 | 4506 |
| minecraft:soul_sand | common | 4481.8 | 4518 | +0.54 | 4532 |
| minecraft:soul_soil | common | 4481.8 | 4413 | -1.03 | 4422 |
| minecraft:spruce_leaves | decorative | 4481.8 | 4595 | +1.69 | 4605 |
| minecraft:spruce_log | decorative | 4481.8 | 4560 | +1.17 | 4572 |
| minecraft:spruce_planks | decorative | 4481.8 | 4436 | -0.68 | 4448 |
| minecraft:spruce_wood | decorative | 4481.8 | 4445 | -0.55 | 4454 |
| minecraft:stone | common | 4481.8 | 4391 | -1.36 | 4407 |
| minecraft:stone_bricks | building | 4481.8 | 4540 | +0.87 | 4552 |
| minecraft:stripped_acacia_log | decorative | 4481.8 | 4475 | -0.10 | 4487 |
| minecraft:stripped_acacia_wood | decorative | 4481.8 | 4515 | +0.50 | 4526 |
| minecraft:stripped_bamboo_block | decorative | 4481.8 | 4401 | -1.21 | 4407 |
| minecraft:stripped_birch_log | decorative | 4481.8 | 4521 | +0.59 | 4536 |
| minecraft:stripped_birch_wood | decorative | 4481.8 | 4353 | -1.93 | 4360 |
| minecraft:stripped_cherry_log | decorative | 4481.8 | 4584 | +1.53 | 4592 |
| minecraft:stripped_cherry_wood | decorative | 4481.8 | 4654 | +2.58 | 4663 |
| minecraft:stripped_crimson_hyphae | decorative | 4481.8 | 4399 | -1.24 | 4404 |
| minecraft:stripped_crimson_stem | decorative | 4481.8 | 4449 | -0.49 | 4454 |
| minecraft:stripped_dark_oak_log | decorative | 4481.8 | 4592 | +1.65 | 4601 |
| minecraft:stripped_dark_oak_wood | decorative | 4481.8 | 4575 | +1.39 | 4588 |
| minecraft:stripped_jungle_log | decorative | 4481.8 | 4449 | -0.49 | 4460 |
| minecraft:stripped_jungle_wood | decorative | 4481.8 | 4514 | +0.48 | 4523 |
| minecraft:stripped_mangrove_log | decorative | 4481.8 | 4509 | +0.41 | 4517 |
| minecraft:stripped_mangrove_wood | decorative | 4481.8 | 4448 | -0.51 | 4456 |
| minecraft:stripped_oak_log | decorative | 4481.8 | 4423 | -0.88 | 4436 |
| minecraft:stripped_oak_wood | decorative | 4481.8 | 4428 | -0.80 | 4433 |
| minecraft:stripped_pale_oak_log | decorative | 4481.8 | 4548 | +0.99 | 4562 |
| minecraft:stripped_pale_oak_wood | decorative | 4481.8 | 4476 | -0.09 | 4490 |
| minecraft:stripped_poplar_log | decorative | 4481.8 | 4341 | -2.11 | 4347 |
| minecraft:stripped_poplar_wood | decorative | 4481.8 | 4509 | +0.41 | 4517 |
| minecraft:stripped_spruce_log | decorative | 4481.8 | 4337 | -2.17 | 4347 |
| minecraft:stripped_spruce_wood | decorative | 4481.8 | 4606 | +1.86 | 4616 |
| minecraft:stripped_warped_hyphae | decorative | 4481.8 | 4499 | +0.26 | 4510 |
| minecraft:stripped_warped_stem | decorative | 4481.8 | 4557 | +1.12 | 4566 |
| minecraft:sulfur | decorative | 4481.8 | 4474 | -0.12 | 4482 |
| minecraft:sulfur_bricks | building | 4481.8 | 4461 | -0.31 | 4471 |
| minecraft:terracotta | common | 4481.8 | 4463 | -0.28 | 4471 |
| minecraft:tinted_glass | decorative | 4481.8 | 4458 | -0.36 | 4470 |
| minecraft:tnt | tnt | 4481.8 | 4537 | +0.83 | 4064 |
| minecraft:tuff | common | 4481.8 | 4383 | -1.48 | 4391 |
| minecraft:tuff_bricks | building | 4481.8 | 4431 | -0.76 | 4439 |
| minecraft:verdant_froglight | functional | 4481.8 | 4535 | +0.80 | 4547 |
| minecraft:warped_hyphae | decorative | 4481.8 | 4408 | -1.10 | 4420 |
| minecraft:warped_planks | decorative | 4481.8 | 4599 | +1.75 | 4607 |
| minecraft:warped_stem | decorative | 4481.8 | 4557 | +1.12 | 4560 |
| minecraft:warped_wart_block | decorative | 4481.8 | 4448 | -0.51 | 4456 |
| minecraft:water | water | 4481.8 | 4437 | -0.67 | 4346 |
| minecraft:waxed_chiseled_copper | decorative | 4481.8 | 4449 | -0.49 | 4460 |
| minecraft:waxed_copper_block | decorative | 4481.8 | 4406 | -1.13 | 4420 |
| minecraft:waxed_copper_bulb | decorative | 4481.8 | 4633 | +2.26 | 4643 |
| minecraft:waxed_copper_grate | decorative | 4481.8 | 4483 | +0.02 | 4491 |
| minecraft:waxed_cut_copper | decorative | 4481.8 | 4531 | +0.74 | 4539 |
| minecraft:waxed_exposed_chiseled_copper | decorative | 4481.8 | 4595 | +1.69 | 4608 |
| minecraft:waxed_exposed_copper | decorative | 4481.8 | 4538 | +0.84 | 4550 |
| minecraft:waxed_exposed_copper_bulb | decorative | 4481.8 | 4545 | +0.95 | 4555 |
| minecraft:waxed_exposed_copper_grate | decorative | 4481.8 | 4565 | +1.24 | 4576 |
| minecraft:waxed_exposed_cut_copper | decorative | 4481.8 | 4493 | +0.17 | 4500 |
| minecraft:waxed_oxidized_chiseled_copper | decorative | 4481.8 | 4449 | -0.49 | 4464 |
| minecraft:waxed_oxidized_copper | decorative | 4481.8 | 4470 | -0.18 | 4476 |
| minecraft:waxed_oxidized_copper_bulb | decorative | 4481.8 | 4355 | -1.90 | 4365 |
| minecraft:waxed_oxidized_copper_grate | decorative | 4481.8 | 4529 | +0.71 | 4542 |
| minecraft:waxed_oxidized_cut_copper | decorative | 4481.8 | 4481 | -0.01 | 4488 |
| minecraft:waxed_weathered_chiseled_copper | decorative | 4481.8 | 4437 | -0.67 | 4447 |
| minecraft:waxed_weathered_copper | decorative | 4481.8 | 4471 | -0.16 | 4493 |
| minecraft:waxed_weathered_copper_bulb | decorative | 4481.8 | 4452 | -0.45 | 4469 |
| minecraft:waxed_weathered_copper_grate | decorative | 4481.8 | 4584 | +1.53 | 4593 |
| minecraft:waxed_weathered_cut_copper | decorative | 4481.8 | 4430 | -0.77 | 4441 |
| minecraft:wet_sponge | functional | 4481.8 | 4474 | -0.12 | 4489 |
| minecraft:white_concrete | building | 4481.8 | 4493 | +0.17 | 4502 |
| minecraft:white_glazed_terracotta | decorative | 4481.8 | 4332 | -2.24 | 4342 |
| minecraft:white_stained_glass | decorative | 4481.8 | 4430 | -0.77 | 4440 |
| minecraft:white_terracotta | common | 4481.8 | 4424 | -0.86 | 4436 |
| minecraft:white_wool | decorative | 4481.8 | 4516 | +0.51 | 4522 |
| minecraft:yellow_concrete | building | 4481.8 | 4488 | +0.09 | 4497 |
| minecraft:yellow_glazed_terracotta | decorative | 4481.8 | 4413 | -1.03 | 4426 |
| minecraft:yellow_poplar_leaves | decorative | 4481.8 | 4566 | +1.26 | 4576 |
| minecraft:yellow_stained_glass | decorative | 4481.8 | 4500 | +0.27 | 4509 |
| minecraft:yellow_terracotta | common | 4481.8 | 4494 | +0.18 | 4504 |
| minecraft:yellow_wool | decorative | 4481.8 | 4555 | +1.10 | 4565 |

</details>
