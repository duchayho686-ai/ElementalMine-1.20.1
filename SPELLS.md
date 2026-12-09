# Bảng 204 chiêu thức (34 nguyên tố x 6)

Mỗi nguyên tố có 6 chiêu: ô 1 đến 4 là chiêu thường, ô 5 là chiêu cuối (cần tụ lực), ô 6 là Ultra Ultimate (tụ lực lâu hơn, mạnh hơn). Trong ngoặc là biến thể (`SpellShape`). Từ 0.10.0, 7 nguyên tố Đợt 1 có bộ chiêu viết riêng; từ 0.11.0 thêm 6 nguyên tố Đợt 2 (lava, ice, nature, plasma, crystal, spirit); từ 0.12.0 thêm 7 nguyên tố Đợt 3 (gravity, light, darkness, nightmare, time, phoenix, dragon); từ 0.13.0 thêm 14 nguyên tố Thượng Phẩm của Đợt 4, nên cả 34 nguyên tố đều có 6 chiêu viết riêng.
Thông số chi tiết nằm trong `spell/data/*.java`. Sát thương đã nhân hệ số bậc (Khởi Đầu 1.0, Cơ Bản 1.1, Dung Hợp 1.25, Hiếm 1.4, Thượng Phẩm 1.6).
Từ 0.10.0 không còn chiêu khiên; từ 0.13.0 không còn ô nào ghi SPHERE_SHIELD.

| Nguyên tố | Chiêu 1 | Chiêu 2 | Chiêu 3 | Chiêu 4 | Chiêu cuối | Ultra Ultimate |
|---|---|---|---|---|---|---|
| fire | Hỏa Cầu Nổ (ORB) | Hỏa Long Phun (LASER) | Hỏa Tốc (DASH) | Mưa Thiên Thạch (METEOR_SHOWER) | Luyện Ngục Bùng Nổ (NOVA) | Thiên Thạch Diệt Thế (GIANT_METEOR) |
| water | Bong Bóng Giam (ORB) | Thác Lũ (WIDE_BEAM) | Lướt Sóng (SURF) | Xoáy Nước (WHIRLPOOL) | Sóng Thần (TIDAL_WAVE) | Đại Hải Xoáy (MAELSTROM) |
| grass | Mưa Gai (BARRAGE) | Rễ Cây Trói (ROOT_BIND) | Nhảy Dây Leo (LEAP) | Bào Tử Độc (SPORE_CLOUD) | Rừng Gai (THORN_FOREST) | Cây Thế Giới (WORLD_TREE) |
| wind | Phong Nhận (BARRAGE) | Hất Tung Liên Hoàn (UPDRAFT) | Thuận Phong (FLIGHT) | Lốc Xoáy (CYCLONE) | Vòi Rồng (TORNADO) | Siêu Bão (SUPERSTORM) |
| storm | Sét Chuỗi (PIERCING_BOLT) | Lôi Quang (LASER) | Dịch Chuyển Tia Chớp (BLINK) | Thiên Lôi (THUNDER_STRIKE) | Bão Sấm Sét (THUNDERSTORM) | Lôi Thần Phán Quyết (THUNDER_GOD) |
| earth | Ném Tảng Đá (ORB) | Gai Đá (SPIKE_LINE) | Địa Chấn Bộ (LEAP) | Tường Đất (WALL) | Đại Địa Chấn (QUAKE) | Địa Liệt (TECTONIC_RIFT) |
| sound | Sóng Âm Xuyên Thấu (BARRAGE) | Cộng Hưởng Nổ (SHOCKWAVE) | Bước Vọng (DASH) | Âm Bạo (CONE_BLAST) | Giao Hưởng Điếc Tai (QUAKE) | Giao Hưởng Hủy Diệt (SONIC_CATACLYSM) |
| lava | Cầu Dung Nham (ORB) | Hồ Dung Nham (LAVA_POOL) | Lướt Nham Thạch (DASH) | Mạch Phun Núi Lửa (MAGMA_GEYSERS) | Núi Lửa Thịnh Nộ (VOLCANO) | Đại Hồng Thủy Dung Nham (LAVA_FLOOD) |
| ice | Mảnh Băng (BARRAGE) | Ngục Băng (ORB) | Trượt Băng (ICE_SLIDE) | Bão Tuyết (BLIZZARD) | Độ Không Tuyệt Đối (TEMPEST) | Kỷ Băng Hà (ICE_AGE) |
| nature | Bầy Hạt Giống (HOMING_SWARM) | Dây Leo Tích Điện (CHARGED_VINES) | Nhảy Hoang Dã (LEAP) | Hào Quang Sự Sống (HEAL_AURA) | Cơn Thịnh Nộ Gaia (TEMPEST) | Mạng Dây Leo Sấm Sét (VINE_WEB) |
| plasma | Giáo Plasma (PIERCING_BOLT) | Tia Plasma (WIDE_BEAM) | Lướt Ion (DASH) | Bộc Phá Nhiệt (THERMAL_BURST) | Siêu Tân Tinh Plasma (SUPERNOVA) | Tia Hủy Diệt Plasma (PLASMA_SWEEP) |
| crystal | Mảnh Pha Lê (PIERCING_BOLT) | Lồng Pha Lê (ORB) | Bước Pha Lê (BLINK) | Gương Lăng Kính (PRISM_MIRROR) | Đại Họa Pha Lê (NOVA) | Thánh Đường Pha Lê (CRYSTAL_CATHEDRAL) |
| spirit | Bầy Ma Trơi (HOMING_SWARM) | Sóng Linh Hồn (SHOCKWAVE) | Bước Hồn Ma (PHASE) | Xích Linh Hồn (SOUL_CHAIN) | Bão Linh Hồn (TEMPEST) | Đạo Quân Linh Hồn (SOUL_LEGION) |
| gravity | Cầu Trọng Lực (ORB) | Giếng Trọng Lực (GRAVITY_WELL) | Cưỡi Đá Trọng Lực (BLOCK_RIDE, giữ phím) | Ép Trọng Lực (GRAVITY_PRESS) | Trọng Lực Nghiền Nát (GRAVITY_CRUSH) | Thiên Thạch Trọng Lực (GRAVITY_METEOR) |
| light | Thương Ánh Sáng (PIERCING_BOLT) | Tia Quang Minh (LASER) | Quang Tốc Bộ (BLINK) | Bùng Chớp (FLASH_BURST) | Mưa Phán Xét (HOLY_RAIN) | Thương Trời (SKY_LANCES) |
| darkness | Cầu Bóng Tối (ORB) | Sương Đen (DARK_FOG) | Ảnh Bộ (BLINK) | Hố Bóng Tối (SHADOW_PIT) | Nhật Thực (VORTEX) | Vực Thẳm (ABYSS) |
| nightmare | Bầy Khiếp Sợ (HOMING_SWARM) | Sóng Kinh Hoàng (SHOCKWAVE) | Bóng Ma Rình Rập (SHADOW_BEHIND) | Phục Kích Bóng Ma (PHANTOM_AMBUSH) | Ác Mộng Vô Tận (TEMPEST) | Cõi Ác Mộng (NIGHTMARE_REALM) |
| time | Tia Thời Không (PIERCING_BOLT) | Vùng Chậm (SLOW_FIELD) | Nhảy Thời Gian (BLINK) | Tua Ngược (REWIND) | Ngưng Đọng Thời Gian (TIME_STOP) | Sụp Đổ Thời Gian (TIME_COLLAPSE) |
| phoenix | Lông Vũ Phượng Hoàng (BARRAGE) | Lửa Hồi Sinh (HEALING_FLAME) | Phượng Hoàng Lượn (FLIGHT) | Cánh Lửa (CONE_BLAST) | Phượng Hoàng Giáng Thế (BEAST_CHARGE) | Phượng Hoàng Tái Sinh (PHOENIX_REBIRTH) |
| dragon | Long Hỏa Cầu (ORB) | Hơi Thở Rồng (WIDE_BEAM) | Vồ Vuốt Rồng (CLAW_POUNCE) | Tiếng Gầm Rồng (DRAGON_ROAR) | Cuồng Long Xung Kích (BEAST_CHARGE) | Hóa Rồng (DRAGON_FORM) |
| void | Thương Hư Không (PIERCING_BOLT) | Trường Hư Vô (NULL_FIELD) | Cổng Hư Không (VOID_GATE) | Khe Nứt Hư Không (VOID_RIFT) | Hư Vô Nuốt Chửng (BLACK_HOLE) | Xóa Sổ Hư Không (VOID_ERASURE) |
| spectrum | Mưa Lăng Kính (BARRAGE) | Quạt Cầu Vồng (RAINBOW_FAN) | Bước Khúc Xạ (BLINK) | Lăng Kính Khuếch Đại (PRISM_MIRROR) | Bão Quang Phổ (TEMPEST) | Thác Quang Phổ (SPECTRUM_CASCADE) |
| space | Cầu Tinh Tú (ORB) | Tia Vũ Trụ (WIDE_BEAM) | Dịch Chuyển Không Gian (BLINK) | Trảm Không Gian (SPACE_SLASH) | Mưa Sao Băng (METEOR_STORM) | Hố Đen (SINGULARITY) |
| reaper | Lưỡi Hái Linh Hồn (PIERCING_BOLT) | Dấu Ấn Tử Thần (DEATH_MARK) | U Hồn Xuyên Thấu (PHASE) | Lưỡi Hái Xoáy (SCYTHE_SPIN) | Tử Thần Gặt Hái (REAPER_SCYTHE) | Thần Chết (GRIM_REAPER) |
| chaos | Cầu Hỗn Mang (HOMING_SWARM) | Tia Entropy (LASER) | Bước Hỗn Loạn (BLINK) | Trường Hỗn Mang (CHAOS_FIELD) | Hỗn Mang Đại Loạn (TEMPEST) | Mưa Hủy Diệt (CHAOS_RAIN) |
| aurora | Tia Cực Quang (BARRAGE) | Dải Lụa Cực Quang (AURORA_RIBBON) | Lướt Cực Quang (FLIGHT) | Màn Cực Quang (HEAL_AURA) | Bão Địa Cực (TEMPEST) | Màn Trời Cực Quang (AURORA_CURTAIN) |
| explosion | Lựu Đạn (ORB) | Bom Hẹn Giờ (TIMED_BOMB) | Nhảy Tên Lửa (LEAP) | Bãi Mìn (MINEFIELD) | Siêu Bom Megaton (NOVA) | Bom Hạt Nhân (NUKE) |
| illusion | Đạn Ảo Ảnh (HOMING_SWARM) | Ảo Giác (SHOCKWAVE) | Hoán Đổi (SWAP_PLACES) | Ảnh Gương (DECOY) | Đạo Quân Ảo Ảnh (ILLUSION_CLONES) | Mê Cung Gương (MIRROR_MAZE) |
| acid | Phun Axit (ORB) | Vũng Ăn Mòn (GOO_POOL) | Trượt Axit (DASH) | Phun Axit Diện Rộng (CONE_BLAST) | Mưa Axit (TEMPEST) | Đại Hồng Thủy Axit (ACID_DELUGE) |
| angel | Lông Vũ Thánh (HOMING_SWARM) | Thần Quang (LASER) | Cánh Thiên Thần (FLIGHT) | Thanh Tẩy (PURIFY) | Mưa Ánh Sáng Thiên Đường (HOLY_RAIN) | Thiên Phạt (HEAVEN_PILLAR) |
| slime | Cục Nhờn (ORB) | Vũng Nhờn Dính (GOO_POOL) | Bật Nảy (LEAP) | Vòm Bật Ngược (BOUNCE_DOME) | Đại Hồng Thủy Nhờn (TIDAL_WAVE) | Slime Khổng Lồ (GIANT_SLIME) |
| technology | Tên Lửa Dẫn Đường (HOMING_SWARM) | Pháo Plasma (WIDE_BEAM) | Tăng Tốc Phản Lực (FLIGHT) | Loạt Tên Lửa (MISSILE_SALVO) | Pháo Quỹ Đạo (ORBITAL_STRIKE) | Mạng Vệ Tinh Quỹ Đạo (ORBITAL_ARRAY) |
| creation | Cầu Sáng Thế (HOMING_SWARM) | Tháp Pháo (TURRET) | Bước Sáng Tạo (BLINK) | Tường Thành (WALL) | Tháp Sáng Thế (NOVA) | Pháo Đài Chiến Đấu (FORTRESS) |
| solar | Cầu Lửa Mặt Trời (ORB) | Tia Mặt Trời (WIDE_BEAM) | Lướt Thái Dương (DASH) | Nhật Hoa (CORONA) | Mặt Trời Giáng Thế (SUN_FALL) | Mặt Trời Nhân Tạo (ARTIFICIAL_SUN) |
