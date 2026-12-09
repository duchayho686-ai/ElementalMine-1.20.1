# ElementalMine 0.21.0 damage balance

Score = main target damage + 15% of damage to the 4 side dummies, measured with `/elm bench` (1000 HP pillagers, no mastery, no summons).

Slot targets (Starter level): skill 1: 33.4, skill 2: 81.8, skill 3: 13.5, skill 4: 64.3, skill 5: 217.3, skill 6: 304.2

Tier multipliers: STARTER x1.00, BASIC x1.05, COMMON_FUSION x1.12, RARE x1.20, SUPERIOR x1.30

| id | tier | slot | score | target | factor | new score |
|---|---|---|---|---|---|---|
| fire:0 | STARTER | 1 | 45.2 | 33.4 | 0.74 | 33.4 |
| fire:1 | STARTER | 2 | 94.0 | 81.8 | 0.87 | 81.7 |
| fire:2 | STARTER | 3 | 0.0 | 13.5 | 1.00 (support) | 0.0 |
| fire:3 | STARTER | 4 | 55.8 | 64.3 | 1.15 | 64.2 |
| fire:4 | STARTER | 5 | 142.3 | 217.3 | 1.53 | 217.7 |
| fire:5 | STARTER | 6 | 473.4 | 304.2 | 0.64 | 303.0 |
| grass:0 | STARTER | 1 | 29.8 | 33.4 | 1.12 | 33.3 |
| grass:1 | STARTER | 2 | 60.1 | 81.8 | 1.36 | 81.7 |
| grass:2 | STARTER | 3 | 0.0 | 13.5 | 1.00 (support) | 0.0 |
| grass:3 | STARTER | 4 | 65.1 | 64.3 | 0.99 | 64.5 |
| grass:4 | STARTER | 5 | 233.3 | 217.3 | 0.93 | 216.9 |
| grass:5 | STARTER | 6 | 413.1 | 304.2 | 0.74 | 305.7 |
| water:0 | STARTER | 1 | 35.6 | 33.4 | 0.94 | 33.5 |
| water:1 | STARTER | 2 | 65.4 | 81.8 | 1.25 | 81.8 |
| water:2 | STARTER | 3 | 0.0 | 13.5 | 1.00 (support) | 0.0 |
| water:3 | STARTER | 4 | 66.4 | 64.3 | 0.97 | 64.4 |
| water:4 | STARTER | 5 | 114.6 | 217.3 | 1.80 | 206.2 |
| water:5 | STARTER | 6 | 246.4 | 304.2 | 1.23 | 303.1 |
| earth:0 | BASIC | 1 | 25.3 | 35.1 | 1.38 | 35.0 |
| earth:1 | BASIC | 2 | 60.6 | 85.9 | 1.42 | 86.1 |
| earth:2 | BASIC | 3 | 0.0 | 14.2 | 1.00 (support) | 0.0 |
| earth:3 | BASIC | 4 | 1.4 | 67.5 | 1.00 (support) | 1.4 |
| earth:4 | BASIC | 5 | 138.5 | 228.2 | 1.65 | 228.6 |
| earth:5 | BASIC | 6 | 207.2 | 319.4 | 1.54 | 319.1 |
| sound:0 | BASIC | 1 | 28.9 | 35.1 | 1.21 | 35.0 |
| sound:1 | BASIC | 2 | 59.7 | 85.9 | 1.44 | 86.0 |
| sound:2 | BASIC | 3 | 0.0 | 14.2 | 1.00 (support) | 0.0 |
| sound:3 | BASIC | 4 | 43.7 | 67.5 | 1.54 | 67.3 |
| sound:4 | BASIC | 5 | 159.3 | 228.2 | 1.43 | 227.8 |
| sound:5 | BASIC | 6 | 191.5 | 319.4 | 1.67 | 319.7 |
| storm:0 | BASIC | 1 | 26.7 | 35.1 | 1.31 | 35.0 |
| storm:1 | BASIC | 2 | 72.9 | 85.9 | 1.18 | 86.0 |
| storm:2 | BASIC | 3 | 14.5 | 14.2 | 0.98 | 14.2 |
| storm:3 | BASIC | 4 | 47.4 | 67.5 | 1.43 | 67.7 |
| storm:4 | BASIC | 5 | 393.3 | 228.2 | 0.58 | 228.1 |
| storm:5 | BASIC | 6 | 583.0 | 319.4 | 0.55 | 320.6 |
| wind:0 | BASIC | 1 | 23.5 | 35.1 | 1.49 | 35.0 |
| wind:1 | BASIC | 2 | 50.2 | 85.9 | 1.71 | 85.8 |
| wind:2 | BASIC | 3 | 0.0 | 14.2 | 1.00 (support) | 0.0 |
| wind:3 | BASIC | 4 | 39.1 | 67.5 | 1.73 | 67.6 |
| wind:4 | BASIC | 5 | 159.7 | 228.2 | 1.43 | 228.3 |
| wind:5 | BASIC | 6 | 301.2 | 319.4 | 1.06 | 319.3 |
| crystal:0 | COMMON_FUSION | 1 | 28.1 | 37.4 | 1.33 | 37.4 |
| crystal:1 | COMMON_FUSION | 2 | 46.0 | 91.6 | 1.80 | 82.9 |
| crystal:2 | COMMON_FUSION | 3 | 8.0 | 15.1 | 1.00 | 8.0 |
| crystal:3 | COMMON_FUSION | 4 | 82.4 | 72.0 | 0.87 | 71.7 |
| crystal:4 | COMMON_FUSION | 5 | 172.9 | 243.4 | 1.41 | 243.8 |
| crystal:5 | COMMON_FUSION | 6 | 249.6 | 340.7 | 1.37 | 341.9 |
| ice:0 | COMMON_FUSION | 1 | 38.2 | 37.4 | 0.98 | 37.5 |
| ice:1 | COMMON_FUSION | 2 | 45.0 | 91.6 | 1.80 | 81.0 |
| ice:2 | COMMON_FUSION | 3 | 0.0 | 15.1 | 1.00 (support) | 0.0 |
| ice:3 | COMMON_FUSION | 4 | 71.6 | 72.0 | 1.01 | 72.3 |
| ice:4 | COMMON_FUSION | 5 | 399.6 | 243.4 | 0.61 | 243.7 |
| ice:5 | COMMON_FUSION | 6 | 245.5 | 340.7 | 1.39 | 341.2 |
| lava:0 | COMMON_FUSION | 1 | 47.0 | 37.4 | 0.80 | 37.6 |
| lava:1 | COMMON_FUSION | 2 | 140.9 | 91.6 | 0.65 | 91.6 |
| lava:2 | COMMON_FUSION | 3 | 0.0 | 15.1 | 1.00 (support) | 0.0 |
| lava:3 | COMMON_FUSION | 4 | 82.0 | 72.0 | 0.88 | 72.2 |
| lava:4 | COMMON_FUSION | 5 | 464.4 | 243.4 | 0.55 | 255.4 |
| lava:5 | COMMON_FUSION | 6 | 637.4 | 340.7 | 0.55 | 350.6 |
| nature:0 | COMMON_FUSION | 1 | 21.6 | 37.4 | 1.74 | 37.5 |
| nature:1 | COMMON_FUSION | 2 | 79.4 | 91.6 | 1.15 | 91.4 |
| nature:2 | COMMON_FUSION | 3 | 0.0 | 15.1 | 1.00 (support) | 0.0 |
| nature:3 | COMMON_FUSION | 4 | 76.8 | 72.0 | 0.94 | 72.2 |
| nature:4 | COMMON_FUSION | 5 | 406.1 | 243.4 | 0.60 | 243.6 |
| nature:5 | COMMON_FUSION | 6 | 230.6 | 340.7 | 1.48 | 341.3 |
| plasma:0 | COMMON_FUSION | 1 | 35.8 | 37.4 | 1.05 | 37.6 |
| plasma:1 | COMMON_FUSION | 2 | 72.9 | 91.6 | 1.26 | 91.8 |
| plasma:2 | COMMON_FUSION | 3 | 0.0 | 15.1 | 1.00 (support) | 0.0 |
| plasma:3 | COMMON_FUSION | 4 | 63.9 | 72.0 | 1.13 | 72.2 |
| plasma:4 | COMMON_FUSION | 5 | 195.5 | 243.4 | 1.24 | 242.5 |
| plasma:5 | COMMON_FUSION | 6 | 237.0 | 340.7 | 1.44 | 341.3 |
| spirit:0 | COMMON_FUSION | 1 | 22.8 | 37.4 | 1.64 | 37.4 |
| spirit:1 | COMMON_FUSION | 2 | 55.4 | 91.6 | 1.65 | 91.4 |
| spirit:2 | COMMON_FUSION | 3 | 0.0 | 15.1 | 1.00 (support) | 0.0 |
| spirit:3 | COMMON_FUSION | 4 | 63.6 | 72.0 | 1.13 | 71.8 |
| spirit:4 | COMMON_FUSION | 5 | 406.1 | 243.4 | 0.60 | 243.6 |
| spirit:5 | COMMON_FUSION | 6 | 424.6 | 340.7 | 0.80 | 339.7 |
| darkness:0 | RARE | 1 | 80.3 | 40.1 | 0.55 | 44.2 |
| darkness:1 | RARE | 2 | 161.6 | 98.2 | 0.61 | 98.6 |
| darkness:2 | RARE | 3 | 8.9 | 16.2 | 1.00 | 8.9 |
| darkness:3 | RARE | 4 | 93.2 | 77.2 | 0.83 | 77.3 |
| darkness:4 | RARE | 5 | 393.0 | 260.8 | 0.66 | 259.4 |
| darkness:5 | RARE | 6 | 476.0 | 365.1 | 0.77 | 366.5 |
| dragon:0 | RARE | 1 | 55.2 | 40.1 | 0.73 | 40.3 |
| dragon:1 | RARE | 2 | 138.1 | 98.2 | 0.71 | 98.1 |
| dragon:2 | RARE | 3 | 53.3 | 16.2 | 0.55 | 29.3 |
| dragon:3 | RARE | 4 | 97.6 | 77.2 | 0.79 | 77.1 |
| dragon:4 | RARE | 5 | 206.4 | 260.8 | 1.26 | 260.1 |
| dragon:5 | RARE | 6 | 556.5 | 365.1 | 0.66 | 367.3 |
| gravity:0 | RARE | 1 | 55.8 | 40.1 | 0.72 | 40.2 |
| gravity:1 | RARE | 2 | 96.3 | 98.2 | 1.02 | 98.2 |
| gravity:2 | RARE | 3 | 28.3 | 16.2 | 0.57 | 16.1 |
| gravity:3 | RARE | 4 | 84.4 | 77.2 | 0.91 | 76.8 |
| gravity:4 | RARE | 5 | 431.9 | 260.8 | 0.60 | 259.1 |
| gravity:5 | RARE | 6 | 220.2 | 365.1 | 1.66 | 365.6 |
| light:0 | RARE | 1 | 43.8 | 40.1 | 0.92 | 40.3 |
| light:1 | RARE | 2 | 80.8 | 98.2 | 1.21 | 97.8 |
| light:2 | RARE | 3 | 8.9 | 16.2 | 1.00 | 8.9 |
| light:3 | RARE | 4 | 103.5 | 77.2 | 0.75 | 77.6 |
| light:4 | RARE | 5 | 56.4 | 260.8 | 1.80 | 101.5 |
| light:5 | RARE | 6 | 742.2 | 365.1 | 0.55 | 408.2 |
| nightmare:0 | RARE | 1 | 40.7 | 40.1 | 0.99 | 40.3 |
| nightmare:1 | RARE | 2 | 80.2 | 98.2 | 1.22 | 97.8 |
| nightmare:2 | RARE | 3 | 20.5 | 16.2 | 0.79 | 16.2 |
| nightmare:3 | RARE | 4 | 71.5 | 77.2 | 1.08 | 77.2 |
| nightmare:4 | RARE | 5 | 409.1 | 260.8 | 0.64 | 261.9 |
| nightmare:5 | RARE | 6 | 434.8 | 365.1 | 0.84 | 365.2 |
| phoenix:0 | RARE | 1 | 67.5 | 40.1 | 0.59 | 39.8 |
| phoenix:1 | RARE | 2 | 171.9 | 98.2 | 0.57 | 98.0 |
| phoenix:2 | RARE | 3 | 0.0 | 16.2 | 1.00 (support) | 0.0 |
| phoenix:3 | RARE | 4 | 64.5 | 77.2 | 1.20 | 77.4 |
| phoenix:4 | RARE | 5 | 179.5 | 260.8 | 1.45 | 260.3 |
| phoenix:5 | RARE | 6 | 193.0 | 365.1 | 1.80 | 347.3 |
| time:0 | RARE | 1 | 37.1 | 40.1 | 1.08 | 40.1 |
| time:1 | RARE | 2 | 161.6 | 98.2 | 0.61 | 98.6 |
| time:2 | RARE | 3 | 8.9 | 16.2 | 1.00 | 8.9 |
| time:3 | RARE | 4 | 24.2 | 77.2 | 1.00 | 24.2 |
| time:4 | RARE | 5 | 251.0 | 260.8 | 1.04 | 261.0 |
| time:5 | RARE | 6 | 202.7 | 365.1 | 1.80 | 364.9 |
| acid:0 | SUPERIOR | 1 | 33.8 | 43.4 | 1.29 | 43.6 |
| acid:1 | SUPERIOR | 2 | 137.4 | 106.3 | 0.77 | 105.8 |
| acid:2 | SUPERIOR | 3 | 0.0 | 17.6 | 1.00 (support) | 0.0 |
| acid:3 | SUPERIOR | 4 | 47.6 | 83.6 | 1.76 | 83.9 |
| acid:4 | SUPERIOR | 5 | 554.5 | 282.5 | 0.55 | 305.0 |
| acid:5 | SUPERIOR | 6 | 736.4 | 395.5 | 0.55 | 405.0 |
| angel:0 | SUPERIOR | 1 | 43.3 | 43.4 | 1.00 | 43.3 |
| angel:1 | SUPERIOR | 2 | 104.8 | 106.3 | 1.02 | 106.9 |
| angel:2 | SUPERIOR | 3 | 0.0 | 17.6 | 1.00 (support) | 0.0 |
| angel:3 | SUPERIOR | 4 | 29.2 | 83.6 | 1.80 | 52.6 |
| angel:4 | SUPERIOR | 5 | 51.2 | 282.5 | 1.80 | 92.1 |
| angel:5 | SUPERIOR | 6 | 283.3 | 395.5 | 1.40 | 396.7 |
| aurora:0 | SUPERIOR | 1 | 43.6 | 43.4 | 1.00 | 43.6 |
| aurora:1 | SUPERIOR | 2 | 139.7 | 106.3 | 0.76 | 106.2 |
| aurora:2 | SUPERIOR | 3 | 0.0 | 17.6 | 1.00 (support) | 0.0 |
| aurora:3 | SUPERIOR | 4 | 137.7 | 83.6 | 0.61 | 84.0 |
| aurora:4 | SUPERIOR | 5 | 501.0 | 282.5 | 0.56 | 280.6 |
| aurora:5 | SUPERIOR | 6 | 704.1 | 395.5 | 0.56 | 394.3 |
| chaos:0 | SUPERIOR | 1 | 54.9 | 43.4 | 0.79 | 43.4 |
| chaos:1 | SUPERIOR | 2 | 107.9 | 106.3 | 0.99 | 106.8 |
| chaos:2 | SUPERIOR | 3 | 15.4 | 17.6 | 1.00 | 15.4 |
| chaos:3 | SUPERIOR | 4 | 66.9 | 83.6 | 1.25 | 83.6 |
| chaos:4 | SUPERIOR | 5 | 458.3 | 282.5 | 0.62 | 284.2 |
| chaos:5 | SUPERIOR | 6 | 226.2 | 395.5 | 1.75 | 395.9 |
| creation:0 | SUPERIOR | 1 | 43.3 | 43.4 | 1.00 | 43.3 |
| creation:1 | SUPERIOR | 2 | 167.5 | 106.3 | 0.63 | 105.5 |
| creation:2 | SUPERIOR | 3 | 20.4 | 17.6 | 0.86 | 17.6 |
| creation:3 | SUPERIOR | 4 | 9.5 | 83.6 | 1.00 (support) | 9.5 |
| creation:4 | SUPERIOR | 5 | 242.5 | 282.5 | 1.16 | 281.3 |
| creation:5 | SUPERIOR | 6 | 556.4 | 395.5 | 0.71 | 395.1 |
| explosion:0 | SUPERIOR | 1 | 38.9 | 43.4 | 1.12 | 43.6 |
| explosion:1 | SUPERIOR | 2 | 103.4 | 106.3 | 1.03 | 106.5 |
| explosion:2 | SUPERIOR | 3 | 0.0 | 17.6 | 1.00 (support) | 0.0 |
| explosion:3 | SUPERIOR | 4 | 120.9 | 83.6 | 0.69 | 83.4 |
| explosion:4 | SUPERIOR | 5 | 237.7 | 282.5 | 1.19 | 282.8 |
| explosion:5 | SUPERIOR | 6 | 286.0 | 395.5 | 1.38 | 394.7 |
| illusion:0 | SUPERIOR | 1 | 32.2 | 43.4 | 1.35 | 43.5 |
| illusion:1 | SUPERIOR | 2 | 59.7 | 106.3 | 1.78 | 106.3 |
| illusion:2 | SUPERIOR | 3 | 9.6 | 17.6 | 1.00 | 9.6 |
| illusion:3 | SUPERIOR | 4 | 24.0 | 83.6 | 1.00 | 24.0 |
| illusion:4 | SUPERIOR | 5 | 207.2 | 282.5 | 1.36 | 281.8 |
| illusion:5 | SUPERIOR | 6 | 534.0 | 395.5 | 0.74 | 395.2 |
| reaper:0 | SUPERIOR | 1 | 56.3 | 43.4 | 0.77 | 43.4 |
| reaper:1 | SUPERIOR | 2 | 117.2 | 106.3 | 0.91 | 106.7 |
| reaper:2 | SUPERIOR | 3 | 0.0 | 17.6 | 1.00 (support) | 0.0 |
| reaper:3 | SUPERIOR | 4 | 301.4 | 83.6 | 0.55 | 165.8 |
| reaper:4 | SUPERIOR | 5 | 197.8 | 282.5 | 1.43 | 282.8 |
| reaper:5 | SUPERIOR | 6 | 255.2 | 395.5 | 1.55 | 395.5 |
| slime:0 | SUPERIOR | 1 | 30.5 | 43.4 | 1.43 | 43.6 |
| slime:1 | SUPERIOR | 2 | 123.5 | 106.3 | 0.86 | 106.2 |
| slime:2 | SUPERIOR | 3 | 0.0 | 17.6 | 1.00 (support) | 0.0 |
| slime:3 | SUPERIOR | 4 | 84.2 | 83.6 | 0.99 | 83.3 |
| slime:4 | SUPERIOR | 5 | 189.7 | 282.5 | 1.49 | 282.7 |
| slime:5 | SUPERIOR | 6 | 246.7 | 395.5 | 1.60 | 394.7 |
| solar:0 | SUPERIOR | 1 | 51.5 | 43.4 | 0.84 | 43.2 |
| solar:1 | SUPERIOR | 2 | 130.9 | 106.3 | 0.81 | 106.1 |
| solar:2 | SUPERIOR | 3 | 0.0 | 17.6 | 1.00 (support) | 0.0 |
| solar:3 | SUPERIOR | 4 | 328.8 | 83.6 | 0.55 | 180.8 |
| solar:4 | SUPERIOR | 5 | 440.5 | 282.5 | 0.64 | 281.9 |
| solar:5 | SUPERIOR | 6 | 410.7 | 395.5 | 0.96 | 394.2 |
| space:0 | SUPERIOR | 1 | 32.1 | 43.4 | 1.35 | 43.3 |
| space:1 | SUPERIOR | 2 | 120.6 | 106.3 | 0.88 | 106.1 |
| space:2 | SUPERIOR | 3 | 20.4 | 17.6 | 0.86 | 17.6 |
| space:3 | SUPERIOR | 4 | 74.9 | 83.6 | 1.12 | 83.8 |
| space:4 | SUPERIOR | 5 | 293.1 | 282.5 | 0.96 | 281.3 |
| space:5 | SUPERIOR | 6 | 255.9 | 395.5 | 1.55 | 396.7 |
| spectrum:0 | SUPERIOR | 1 | 53.9 | 43.4 | 0.81 | 43.7 |
| spectrum:1 | SUPERIOR | 2 | 129.9 | 106.3 | 0.82 | 106.5 |
| spectrum:2 | SUPERIOR | 3 | 17.6 | 17.6 | 1.00 | 17.6 |
| spectrum:3 | SUPERIOR | 4 | 124.7 | 83.6 | 0.67 | 83.6 |
| spectrum:4 | SUPERIOR | 5 | 468.9 | 282.5 | 0.60 | 281.3 |
| spectrum:5 | SUPERIOR | 6 | 231.3 | 395.5 | 1.71 | 395.6 |
| technology:0 | SUPERIOR | 1 | 58.3 | 43.4 | 0.74 | 43.1 |
| technology:1 | SUPERIOR | 2 | 119.3 | 106.3 | 0.89 | 106.2 |
| technology:2 | SUPERIOR | 3 | 0.0 | 17.6 | 1.00 (support) | 0.0 |
| technology:3 | SUPERIOR | 4 | 85.3 | 83.6 | 0.98 | 83.6 |
| technology:4 | SUPERIOR | 5 | 441.8 | 282.5 | 0.64 | 282.7 |
| technology:5 | SUPERIOR | 6 | 289.6 | 395.5 | 1.37 | 396.7 |
| void:0 | SUPERIOR | 1 | 51.4 | 43.4 | 0.84 | 43.2 |
| void:1 | SUPERIOR | 2 | 210.5 | 106.3 | 0.55 | 115.7 |
| void:2 | SUPERIOR | 3 | 0.0 | 17.6 | 1.00 (support) | 0.0 |
| void:3 | SUPERIOR | 4 | 101.1 | 83.6 | 0.83 | 83.9 |
| void:4 | SUPERIOR | 5 | 569.6 | 282.5 | 0.55 | 313.3 |
| void:5 | SUPERIOR | 6 | 212.5 | 395.5 | 1.80 | 382.4 |
