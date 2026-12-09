# ElementalMine (Forge 1.20.1)

> Từ bản 0.10.1 mod mang tên chung **ElementalMine** (trước đây là Elemental Battlegrounds). Mã mod bên trong vẫn là `elementalbg` (mod id, package Java, thư mục assets, file config `elementalbg-common.toml`), nên thế giới và cấu hình cũ dùng tiếp được. File jar giờ tên `elementalmine-<phiên bản>.jar`.

## Đã gộp mod 4 trượng (ElementalMine) vào đây (bản 0.2.0)
- **4 trượng**: Trượng Lửa (Hỏa Long Tức), Trượng Băng (Băng Trận), Trượng Sét (Lôi Xích), Trượng Đất (Địa Chấn). Chuột phải dùng phép của trượng. Công thức: nguyên liệu nguyên tố / kim cương / que (xếp dọc).
- Phép trượng là phép riêng của vũ khí, **không chiếm ô** trong bộ 6 chiêu của nguyên tố và không cần mở khóa nguyên tố. Mỗi phép gắn với nguyên tố tương ứng trong bảng 34 (fire, ice, storm, earth).
- Dùng chung hệ thống của mod: mana trong `ElementalProgression`, hồi chiêu lưu theo khóa `staff/<tên>`, bị Choáng/Ngưng Đọng thì không dùng được, sát thương nhân hệ số và lọc đồng minh qua `IElementalBGHooks`.
- Mạng: thêm `StaffFxPacket` (1 gói VFX mỗi lần thi triển, có điểm phụ cho tia sét), `SyncStaffStatePacket` (phép đang chọn + hồi chiêu, chỉ gửi khi đổi), `StaffActionPacket` (chọn / thi triển, server kiểm tra lại).
- Client: `client/hud/ManaHud` (thanh mana; từ 0.8.0 không còn thể lực), `client/hud/SkillHud` (bảng kỹ năng), `client/gui/ElementWheelScreen` (bảng chọn), `client/ModKeys`, `client/ClientInputHandler`, `client/staff/*` (VFX trượng, gộp 1 lần vẽ mỗi frame). Tất cả đăng ký trong `ElementalBGClient.init`, không dùng `@EventBusSubscriber`.

### Phím bấm (Tùy chọn > Điều khiển > Phím tắt > ElementalMine)
- **R**: dùng phép trượng đang chọn (cần cầm một cây trượng bất kỳ).
- **G**: bảng chọn nguyên tố. Giữ G, rê chuột về hướng nguyên tố rồi thả; hoặc nhấn nhanh G rồi bấm chuột / phím 1-4.
- **V**: đổi sang nguyên tố kế tiếp.
- **H**: bật/tắt bảng kỹ năng (bên trái màn hình, hiện khi cầm trượng).

### Thư viện bắt buộc (từ bản 0.7.0, thêm Photon từ 0.8.0)
Cài cùng mod (bỏ vào thư mục `mods`). GeckoLib, PlayerAnimator, Lodestone cần ở cả client lẫn server; Photon mod chỉ bắt buộc ở client nhưng nên cài cả ở server:

| Thư viện | Phiên bản đã thử | Dùng để |
|---|---|---|
| GeckoLib (Forge 1.20.1) | 4.4.9 trở lên | Model 3D động: rồng và phượng hoàng vỗ cánh của chiêu cuối |
| PlayerAnimator (playeranimator, Forge 1.20.1) | 1.0.2-rc1+1.20 trở lên | Động tác nhân vật: tụ lực, phóng chiêu, chiêu cuối, lướt |
| Lodestone (Lodestone Lib 1.20.1) | 1.20.1-1.6.2.1 trở lên | Rung màn hình (và hạt dự phòng khi tắt Photon) |
| Photon (Forge 1.20.1, đã gói sẵn LDLib) | 1.1.17 trở lên | Hạt VFX phát sáng có bloom cho 34 nguyên tố (từ 0.8.0, chỉ cần ở client) |

Curios **không** cần (xem mục 9 về kết quả chạy thử). Thiếu một trong các thư viện trên thì Forge sẽ báo thiếu mod và không vào game.

Mod lấy cảm hứng từ thể loại đấu phép nguyên tố: 34 nguyên tố, 170 chiêu, dung hợp, bộ chiêu 5 ô tự phối.
Giai đoạn 1 là phần nền: build, registry, hooks, mạng, capability tiến trình và texture.

## 1. Kiến trúc tổng thể

```
com.placeholder.modid.elementalbg
├── ElementalBG            @Mod độc lập (xóa khi gộp vào mod khác)
├── ElementalBGModule      điểm nối duy nhất: bootstrap(modBus) + registerNetwork(channel, startId)
├── ElementalBGConfig      file elementalbg-common.toml (mana, tỉ lệ rơi, VFX, giá quay/dung hợp/mở chiêu)
├── registry               ElementalBGRegistries (mọi DeferredRegister), item Mảnh Vỡ / Kim Cương / Cuộn Phép, MobEffect
├── element                Element, ElementTier (5 bậc), ElementStatus, ElementRegistry (34 nguyên tố + công thức dung hợp)
├── spell                  Spell (dữ liệu thuần), SpellArchetype (6 nguyên mẫu), SpellRef "fire:0", SpellRegistry
│   └── archetype          (GĐ2) bộ thực thi server cho 6 nguyên mẫu
├── capability             ElementalProgression (dữ liệu người chơi), Capability + Provider, Events, ProgressionActions
├── integration            IElementalBGHooks, DefaultElementalBGHooks, ElementalBGHooks (holder)
├── network                ElementalBGNetwork + 5 packet
├── entity                 (GĐ2) SpellProjectile / Beam / Zone / Construct
└── client                 ElementalBGClient, ClientPacketHandlers, ClientSpellFx
    ├── render             ElementSparkParticle (GĐ5: renderer GeckoLib, VFX Lodestone)
    ├── gui                (GĐ4) bảng nguyên tố, dung hợp, deck, HUD
    └── anim               (GĐ5) PlayerAnimator
```

Luồng một chiêu (hoàn thiện ở GĐ2): phím 1..5 → packet `CastSpell(slot)` → server kiểm tra bằng
`IElementalBGHooks.canCastSpell` → trừ mana, đặt hồi chiêu → archetype tính va chạm bằng Raycast/AABB
(tối đa 15 đến 20 mục tiêu, quét có giãn nhịp) → gửi đúng **1** `SpellFxPacket` (id nguyên tố, id chiêu, tọa độ, hướng nhìn)
cho người chơi trong bán kính 64 block → client tự dựng toàn bộ hình ảnh và âm thanh.

Nguyên tắc hiệu năng đã áp dụng ngay từ GĐ1:
- Dữ liệu người chơi nằm trong Forge Capability (không static Map), giữ qua `PlayerEvent.Clone`, đồng bộ khi đăng nhập, hồi sinh, đổi chiều không gian.
- Hồi mana chạy mỗi 4 tick; packet mana (8 byte, từ 0.8.0) xét mỗi 8 tick và **chỉ gửi khi giá trị đổi**.
- Snapshot đầy đủ chỉ gửi khi có hành động (quay, mở chiêu, dung hợp, đổi deck), không gửi theo tick.
- Mọi logic tiến trình chạy ở server (`ProgressionActions`); client chỉ gửi yêu cầu.
- Code client nằm trong `client.*`, chỉ được nạp qua `DistExecutor`, server không chạm vào `net.minecraft.client`.
- VFX client: bảng sin/cos tính sẵn, tối đa 12 hạt mỗi hiệu ứng và 40 hạt mỗi tick, bỏ qua khi xa hơn 48 block, ngân sách đếm theo `ClientTickEvent` (không phụ thuộc FPS), xóa sạch khi `LoggingOut`.
- Hạt dùng sheet `PARTICLE_SHEET_TRANSLUCENT` của vanilla (được gộp lệnh vẽ, an toàn với Sodium/Embeddium), không gọi OpenGL thô.

## 2. Bảng 34 nguyên tố

| Bậc | Nguyên tố |
|---|---|
| Starter (3) | fire, water, grass |
| Basic (4) | wind, storm, earth, sound |
| Common Fusion (6) | lava = fire+earth, ice = water+wind, nature = grass+storm, plasma = fire+storm, crystal = water+earth, spirit = grass+wind |
| Rare (7) | gravity, light, darkness, nightmare, time, phoenix, dragon |
| Superior (14) | void = light+darkness, spectrum = crystal+light, space = gravity+void, reaper = darkness+nightmare, chaos = plasma+spirit, aurora, explosion, illusion, acid, angel, slime, technology, creation, solar |

Quy tắc tiến trình (chỉnh trong config):
- Lần đầu vào thế giới: nhận ngẫu nhiên 1 nguyên tố Starter, mở sẵn chiêu 1 và đặt vào ô 1.
- Quay nguyên tố: 3 Kim Cương, trọng số Basic 60 / Rare 30 / Superior 10, chỉ ra nguyên tố chưa có và không phải dung hợp.
- Dung hợp: 5 Kim Cương, cần sở hữu đủ 2 nguyên tố gốc, nguyên tố gốc được giữ lại.
- Mở chiêu: Mảnh Vỡ theo bảng `0/10/20/35/75` nhân hệ số bậc (1 / 1 / 1.5 / 2 / 3).
- Rơi đồ: quái thù địch 30% ra 1 đến 3 Mảnh Vỡ; quái có ít nhất 40 máu tối đa có 8% ra 1 Kim Cương; boss (tag `forge:bosses`) ra 24 Mảnh Vỡ và 3 Kim Cương.
- Chuột phải vào Mảnh Vỡ / Kim Cương để nạp vào ví (ngồi xuống để nạp cả chồng). Cuộn Phép có chiêu sẽ mở khóa chiêu đó miễn phí.

## 3. Build

```
python tools/generate_textures.py   # đã chạy sẵn, chỉ chạy lại khi đổi màu hoặc mod id
./gradlew build                     # JDK 17
./gradlew runClient
```

Phiên bản thư viện nằm trong `gradle.properties`. Hãy kiểm tra lại số phiên bản mới nhất cho 1.20.1 trên maven của
GeckoLib (cloudsmith), PlayerAnimator (maven.kosmx.dev), Lodestone (maven.blamejared.com), Curios (Lodestone cần Curios) và Photon, LDLib (maven.firstdarkdev.xyz). Trong môi trường dev, LDLib và MixinExtras được khai báo riêng vì Forge dev không mở jar lồng trong Photon.

## 4. Gộp vào mod khác

1. Đổi `ElementalBG.MODID` thành mod id của mod chủ, chạy `python tools/generate_textures.py --modid <id>` và đổi tên thư mục `assets/elementalbg` cùng các key `elementalbg` trong `lang/*.json`, `sounds.json`.
2. Xóa annotation `@Mod` trong `ElementalBG` (hoặc xóa class).
3. Trong constructor của mod chủ:

```java
ElementalBGModule.bootstrap(modEventBus);
int nextId = ElementalBGModule.registerNetwork(HOST_CHANNEL, firstFreeId);
```

4. Muốn nối mana/party sang hệ thống khác: `ElementalBGHooks.set(new MyHooks());` với `MyHooks implements IElementalBGHooks`.

## 5. Giai đoạn 2: hệ thống chiêu thức

- Tung chiêu: client gửi `CastSpellPacket(slot)` (phím 1 đến 5 sẽ được gắn ở Giai đoạn 4). Server xử lý qua `SpellCaster`.
- 6 archetype nằm trong `spell.archetype`, mỗi archetype có các `SpellShape` riêng. Thay thế được bằng `SpellArchetypes.override(...)`.
- Thực thể phép nằm trong `entity`. Giai đoạn 2 vẽ bằng hạt ở client tick (NoopRenderer); Giai đoạn 5 thêm renderer GeckoLib.
- Địa hình tạm thời đi qua `spell.terrain.TerrainManager` (hàng đợi theo lô, flag 2) và tự khôi phục bằng `TerrainRestoreData` (SavedData). Tắt được bằng `terrainEffects=false` trong config.
- Xem `CHANGELOG.md` để biết thay đổi của từng bản.

## 6. Giai đoạn 3: dữ liệu chiêu thức

- 170 chiêu nằm trong `spell/data/` (4 file theo bậc), được đăng ký qua `SpellData.registerAll()` trước `SpellRegistry.bootstrap()`.
- Thêm chiêu cho mod khác: gọi `SpellRegistry.register(Spell.builder(...).build())` trước khi bootstrap; ô nào còn trống sẽ được `GeneratedSpellKits` lấp.
- Danh sách tên chiêu: `SPELLS.md`.

## 7. Giai đoạn 4: giao diện và điều khiển

| Phím (mặc định) | Tác dụng |
|---|---|
| Alt trái | Bật/tắt chế độ chiến đấu |
| 1 đến 6 (khi đang chiến đấu) | Tung chiêu ở ô 1 đến 6 của bộ chiêu (ô 6 là Ultra Ultimate, không đổi ô đồ) |
| J | Mở tab Chỉ Số trong bảng Nguyên Tố (Mana, Power, HP, Recovery; mỗi cấp XP được 2 điểm). Nhấn K hoặc J để chuyển tab, nhấn lại phím của tab đang mở để đóng |
| Nhảy khi đang trên không (khi chiến đấu) | Nhảy kép, tốn Mana (`doubleJumpMana`, mặc định 8; trước 0.8.0 là thể lực) |
| K | Bảng Nguyên Tố & Dung Hợp |
| R, G, V, H | Phím của 4 trượng như trước |

- Bảng Nguyên Tố (`client.gui.ElementMenuScreen`): cây 34 nguyên tố theo 5 bậc, quay bằng Kim Cương, dung hợp, mở chiêu bằng Mảnh Vỡ, kéo thả chiêu vào 5 ô. Mọi thao tác gửi `ProgressionActionPacket`, server kiểm tra lại hết.
- HUD chiến đấu (`client.hud.CombatHud`): khi bật chế độ chiến đấu, thanh 6 chiêu thay chỗ thanh công cụ vanilla, có lớp phủ hồi chiêu và báo đỏ khi thiếu mana.
- Từ 0.15.0, khi bật chế độ chiến đấu, món đồ đang cầm vẫn hiện trên tay và dùng được như thường, nhưng không đổi được (cuộn chuột, phím 6 đến 9, phím lấy block và phím F đổi tay đều bị khoá).
- Giá quay, dung hợp, mở chiêu và nhảy kép được server gửi kèm gói đồng bộ, nên bảng luôn hiện đúng giá của server.
- Lệnh `/elm` (`command.EbgCommand`):
  - `/elm info [người chơi]`, `/elm combat on|off [người chơi]`
  - `/elm unlockall`, `/elm element <id>`, `/elm refill` (op, hoặc bật `allowPlayerTestCommands` để người chơi thường thử)
  - `/elm give shards|diamonds <số> [người chơi]`, `/elm deck <1-6> <chiêu>`, `/elm stats points <n>`, `/elm stats reset`, `/elm cast <chiêu> [instant]`, `/elm scroll <chiêu>`, `/elm reset` (op)
  - `/elm resetcd [người chơi]` xoá hồi chiêu (op, hoặc `allowPlayerTestCommands`), `/elm gamerule nocooldown [true|false]` tắt hồi chiêu cả thế giới (gamerule `elmNoCooldown`, op)
  - `/elm bench [all|<nguyên tố>|<nguyên tố>:<số>, ...]` (op): bắn từng chiêu miễn phí vào 5 bia cố định (pillager 1000 máu, không AI, không thuộc hệ nào) và ghi sát thương vào `elm_bench.csv` trong thư mục game, để cân bằng chiêu. Tắt phá block trong lúc đo. Chỉ dùng trong thế giới thử.
  - `/elm combo` (mọi người chơi): xem danh sách phản ứng nguyên tố, bảng khắc chế và hệ của từng nguyên tố.
  - Mã chiêu có dạng `nguyen_to:0` đến `nguyen_to:4`, ví dụ `fire:4` là chiêu cuối của Lửa. Có gợi ý tự động khi gõ.

## 8. Giai đoạn 5: VFX 3 bước cho cả 170 chiêu

Mỗi chiêu chạy đủ 3 bước, mỗi bước chỉ tốn 1 gói tin nhỏ từ server, toàn bộ hình ảnh dựng ở client:

| Bước | Gói tin | Hình ảnh |
|---|---|---|
| Tụ lực | `SpellFxPacket` `FX_CHARGE` (kèm id người dùng, số tick) | Năng lượng tụ ở hai tay, vòng phép dưới chân, hạt bị hút vào. Chiêu cuối: cột rune, vòng xoáy, lõi năng lượng trên đầu, tay giơ cao |
| Bắn ra | `FX_CAST` / `FX_ULTIMATE_RELEASE`, rồi thực thể phép | Lóe sáng ở tay, tay đẩy về trước, thân chiêu (cầu lửa, tia, vùng, khiên, sinh vật...) do thực thể vẽ |
| Trúng địch | `FX_IMPACT` + `SpellHitPacket` | Nổ ở điểm chạm, sóng xung kích, mảnh vỡ, rồi chớp sáng trên từng kẻ bị trúng |

- **Tụ lực cho mọi chiêu**: chiêu thường có thời gian vận ngắn (đạn 6, tia 7, vùng 8, di chuyển 3, khiên 5 tick), chiêu cuối giữ thời gian tụ lực riêng. Chỉnh bằng config `combat.castWindupScale` (0 = tung ngay như trước, 1 = mặc định, tối đa 3). Bị choáng hoặc ngưng đọng giữa chừng thì chiêu bị ngắt.
- **Phong cách riêng cho 34 nguyên tố** (`client/vfx/ElementStyles`): bảng màu, hình hạt (lửa, giọt nước, lá, lông vũ, tinh thể, sao, trăng khuyết, lục giác...), kiểu chuyển động (bốc lên, rơi, bay lả tả, xoáy, giật như sét, quỹ đạo...), mảnh vỡ 3D (khối đá, bát diện tinh thể), và các lớp phụ: tia sét, khói, tia sáng, sóng âm, mặt đồng hồ, cầu vồng.
- **Bộ vẽ** (`client/vfx/VfxPainter`, `VfxPrims`): thuần Java, không phụ thuộc Minecraft, vẽ mọi bước cho 28 hình dạng chiêu. Mỗi hình có lớp nền alpha và lớp sáng cộng màu để màu vẫn rõ trên nền trời ban ngày.
- **Render** (`client/fx/McVfxSink`, `VfxManager`): cả khung hình chỉ 2 lần vẽ (lớp alpha rồi lớp sáng), dùng 1 texture atlas 256x256 (`textures/vfx/atlas.png`, sinh bằng `tools/generate_vfx_atlas.py`). Khôi phục trạng thái OpenGL sau khi vẽ (an toàn với Embeddium/Sodium/Oculus).
- **Giới hạn hiệu năng**: tối đa 160 hiệu ứng cùng lúc (đầy thì thay cái sắp hết), 24000 quad mỗi lượt vẽ, không tạo hiệu ứng xa hơn 64 block, thời gian sống tính theo tick, xóa sạch khi thoát thế giới. Gói "trúng địch" gộp mọi mục tiêu của một chiêu trong 1 tick thành 1 gói (tối đa 20 id).
- **Mô hình 3D**: phân thân của Phân Thân / Đạo Quân Ảo Ảnh dùng chính model người chơi của người dùng; mảnh đá, tinh thể dựng bằng hình khối trong bộ vẽ. Từ 0.7.0 Rồng / Phượng Hoàng là model GeckoLib (mục 9).
- **Hoạt ảnh nhân vật** (`client/fx/CasterPoses`): từ 0.7.0 dùng PlayerAnimator (mục 9); tư thế tay của Minecraft chỉ còn làm phương án dự phòng.
- **Rung camera** (`client/fx/CameraShake`): nhẹ, giảm theo khoảng cách, chỉ khi chiêu cuối nổ hoặc va chạm lớn trong vòng 32 block. Từ 0.7.0 chạy qua Lodestone.

### Công cụ cho nhà phát triển
- Ảnh xem trước không cần Minecraft: bộ vẽ chạy được trong một trình dựng ảnh phần mềm riêng (không kèm trong mod).
- Chế độ demo tự quay ảnh trong game (`client/fx/VfxDemo`), chỉ bật khi chạy client với cờ JVM:
  `./gradlew runClient -Pvfxdemo=all` (hoặc `-Pvfxdemo=fire,water`, `-PvfxdemoNight=true`), tương đương cờ JVM `-Delementalbg.vfxdemo=all`, `-Delementalbg.vfxdemo.world=ebgdemo` (thế giới phải có sẵn trong `saves/`), `-Delementalbg.vfxdemo.night=true`, `-Delementalbg.vfxdemo.quit=false`.
  Mỗi chiêu được tung vào một con Husk đứng yên, ảnh lưu ở `screenshots/ebg_<nguyên tố>_<số>_<bước>.png`.
  Từ 0.7.0 có thêm: `-PvfxdemoOnly=5` (chỉ quay chiêu số 5, có thể ghi danh sách `1,5`), `-PvfxdemoDense=true` (chiêu cuối chụp 2 tick một ảnh), `-PvfxdemoSide=true` (camera nhìn ngang đường bay), `-PvfxdemoNoPaint=true` (ẩn VFX vẽ tay của sinh vật để xem riêng model GeckoLib).
- `/elm cast <chiêu> instant` giờ bỏ qua chi phí và hồi chiêu nhưng vẫn tụ lực, để xem đủ 3 bước VFX.

## 9. Bản 0.7.0: thư viện hình ảnh, đặc tính nguyên tố, chiêu mạnh hơn

### Thư viện được dùng ở đâu
- **PlayerAnimator** (`client/fx/CasterPoses`, `assets/elementalbg/player_animation/*.json`): 5 động tác toàn thân, chuyển mượt 2 đến 5 tick.
  - `ebg_charge`: hai tay đưa ra trước và tách nhau khi tụ lực.
  - `ebg_release`: bước lao tới và đẩy tay khi phóng chiêu.
  - `ebg_ult_charge`: giơ cao hai tay qua đầu, lặp lại cho đến khi chiêu cuối nổ (tự hạ tay nếu chiêu bị hủy).
  - `ebg_ult_release`: đập tay xuống, người đổ về trước.
  - `ebg_dash`: người nghiêng về trước, tay vung ra sau khi lướt.
  Mỗi người chơi có 1 lớp hoạt ảnh `elementalbg:cast` (ưu tiên 1000). Nếu không tìm thấy hoạt ảnh (gói tài nguyên ghi đè, mixin lỗi) thì quay về tư thế tay cũ.
- **Lodestone** (`client/fx/ElementParticles`, `CameraShake`): hạt phát sáng chồng lên bộ VFX tự viết ở cả 3 bước và trong lúc chiêu bay:
  - Tụ lực: hạt bị hút vào tay (chiêu cuối gấp đôi và rộng hơn), chớp sáng ở lõi, tia lửa điện cho nguyên tố sét.
  - Bắn ra: chùm tia lửa theo hướng ngắm, chớp sáng; chiêu cuối nổ tia lửa vòng tròn quanh người.
  - Trúng: chớp sáng, tia lửa văng ra, vòng hạt lan trên mặt đất với va chạm lớn, khói cho nguyên tố có khói, hạt bắn ra từ thân từng kẻ bị trúng.
  - Đường bay: hạt rơi theo sau đạn; vùng phép có hạt bốc lên, rơi xuống, xoáy hoặc bị hút vào tâm tùy nguyên tố; tia sét lan có tia lửa dọc đường.
  - Kiểu hạt theo nguyên tố: lửa bốc lên (wisp), nước và đá rơi xuống (sparkle có trọng lực), lá bay lả tả (twinkle), sét giật (spark), sao xoay quanh (star), bóng tối là khói đen thật (không cộng màu), trọng lực và hư vô co về tâm.
  - Rung màn hình theo vị trí, giảm theo khoảng cách và hướng nhìn, tối đa 6 lần rung chồng nhau. Người chơi chỉnh hoặc tắt trong cấu hình client của Lodestone.
  - Giới hạn: tối đa 15 hạt mỗi hiệu ứng mỗi tick, 120 hạt mỗi tick cho cả thế giới, tối đa 12 thực thể phép tỏa hạt mỗi tick, không tạo hạt xa hơn 48 block, vẫn tuân theo cài đặt Hạt (Giảm bớt / Tối thiểu) của Minecraft.
- **GeckoLib** (`client/fx/BeastRenderer`, `BeastModel`, `BeastAnimatable`, `assets/elementalbg/geo`, `animations`, `textures/entity`): Cuồng Long Xung Kích và Phượng Hoàng Giáng Thế giờ là sinh vật 3D thật: rồng có sừng, hàm đớp, 4 chân, cánh 2 khớp, đuôi 3 đốt; phượng hoàng có mào, cánh lông vũ xòe, đuôi 5 lông. Cánh vỗ, đuôi uốn, thân nhấp nhô, nghiêng theo hướng bay, lớn dần trong 6 tick đầu, phát sáng và nhuộm màu nguyên tố. Dùng cơ chế "replaced entity" của GeckoLib nên thực thể phép phía server không đổi, không thêm gói mạng. Model và texture sinh bằng `tools/generate_beast_models.py`.

### Đặc tính riêng của từng nguyên tố (`spell/ElementTraits`)
Áp ở server mỗi lần chiêu trúng, cộng thêm hiệu ứng trạng thái vốn có. Boss không bao giờ bị kéo, đẩy hay hất. Chiêu cuối mạnh hơn 40%.

| Nguyên tố | Đặc tính |
|---|---|
| Gravity | **Mất Trọng Lực**: bị nhấc bổng lên không, lơ lửng, rồi bị đập mạnh xuống đất (chiêu cuối nhấc cao hơn) |
| Space | Bị hút về điểm nổ rồi nhấc lên lơ lửng |
| Void | Bị hút về điểm nổ |
| Fire, Phoenix | Cháy, lửa lan sang tối đa 2 kẻ đứng gần |
| Solar | Cháy lâu hơn và phát sáng |
| Water | Bị sóng đẩy văng, dập lửa, chậm |
| Grass, Nature, Creation | Bị rễ trói và ghì xuống đất |
| Wind | Bị thổi bay lên cao và ra xa |
| Storm, Plasma, Technology | Sét lan sang tối đa 3 kẻ địch trong 6 block (45% sát thương, choáng ngắn) |
| Earth | Bị hất tung và choáng |
| Sound | Bị sóng âm đẩy văng, buồn nôn |
| Lava | Cháy và bị hất lên |
| Ice, Crystal, Aurora | Đóng băng; đánh trúng kẻ đang đóng băng thì vỡ băng, thêm 50% sát thương |
| Spirit | Người dùng hồi máu, mục tiêu bị đẩy lùi |
| Light, Angel | Phát sáng, người dùng hồi máu |
| Darkness | Bị kéo về phía người dùng, mù |
| Nightmare | Bị hất văng khỏi người dùng, yếu và chậm |
| Time | Mất toàn bộ quán tính, chậm rất nặng |
| Dragon, Explosion | Bị nổ hất tung lên và ra xa |
| Reaper | Héo mòn, người dùng hút máu |
| Illusion | Bị dịch chuyển tới một chỗ ngẫu nhiên gần đó, choáng váng |
| Acid | Độc cấp II và yếu |
| Slime | Bị nảy lên rất cao, dính chậm |
| Spectrum | Ngẫu nhiên: cháy, đóng băng hoặc sét lan |
| Chaos | Ngẫu nhiên 1 trong 6 đặc tính |

### Chiêu mạnh hơn, to hơn, lực hơn (`spell/Spell`)
- Sát thương mọi chiêu x1.3 (`POWER_DAMAGE`).
- Bán kính vùng nổ, vùng phép x1.25 (`POWER_RADIUS`), vùng chạm của đạn to hơn (đạn thường 0.65, mưa đạn và sinh vật tối thiểu 0.8 block).
- Lực đẩy x1.6 cộng thêm 0.25 cho mọi chiêu gây sát thương (`POWER_KNOCKBACK`).
- Hình ảnh VFX to thêm 20% (sprite và tia), vùng phép vẽ đúng kích thước vùng sát thương mới.


## 10. Bản 0.8.0: VFX bằng Photon, bỏ thanh Thể lực

### Photon dựng hạt cho cả 34 nguyên tố (`client/fx/photon`)
- `PhotonRecipes` dựng sẵn bộ phát hạt (ParticleEmitter của Photon) **bằng code**, không cần file `.fx` từ trình chỉnh sửa của Photon. Mỗi nguyên tố và mỗi bước có một bộ mẫu, lưu cache theo `id nguyên tố/bước/biến thể`. Khi phát, `PhotonFx` gọi `shallowCopy()` (dùng chung cấu hình) nên mỗi lần tung chiêu chỉ tạo vài object nhỏ.
- Các bước: `CHARGE`, `CHARGE_ULT` (bám tay người tụ lực), `RELEASE`, `RELEASE_ULT`, `IMPACT`, `IMPACT_BIG`, `HIT`, `TRAIL`, `TRAIL_BIG` (bám đạn), `ZONE` (bám vùng phép, biến thể theo bán kính 1..12), `CHAIN` (biến thể theo độ dài 1..24).
- Màu lấy từ `ElementStyle` (core, main, accent, shadow), kiểu chuyển động từ `ElementStyle.Motion`: RISE bốc lên, FALL rơi (giọt nước, hoặc mảnh tinh thể nếu nguyên tố có khối), FLUTTER lá bay theo noise, JITTER sao giật, SWIRL/ORBIT xoay quanh trục đứng, DRIFT khói trôi, SINK co về tâm.
- Texture hạt tự sinh bằng `tools/generate_photon_textures.py` (glow, spark, star, leaf, drop, ring, shard, streak) vào `assets/elementalbg/textures/photon/`; khói dùng `photon:textures/particle/smoke.png`.
- `ElementParticles` giờ là cổng chuyển: khi Photon có mặt và `vfx.usePhoton = true` thì gọi `PhotonFx`, nếu không thì chạy code hạt Lodestone cũ.
- Giới hạn hiệu năng: mỗi bộ phát tối đa 15 hạt mỗi tick (burst và tốc độ phát đều bị kẹp), `maxParticles` nhỏ cho từng bộ; không tạo hiệu ứng xa hơn 48 block; tối đa 72 bộ phát và khoảng 900 hạt cùng lúc (quá thì bỏ hiệu ứng mới, bỏ bộ phát cũ nhất); bộ phát bám nguồn tự dừng khi không được làm mới 3 tick hoặc sau 30 giây; `PhotonFx.clear()` chạy khi thoát thế giới (qua `VfxManager.clear()`). Không có va chạm khối cho hạt (rẻ hơn).
- Cấu hình (`elementalbg-common.toml`, mục `vfx`): `usePhoton`, `photonBloom`.

### Bỏ thanh Thể lực
- `ElementalProgression` không còn thể lực; NBT cũ có khoá `Stamina` vẫn đọc được (bị bỏ qua).
- `Spell.Builder.stamina(x)` vẫn dùng được trong bảng chiêu nhưng được đổi thành mana: `mana += x * Spell.STAMINA_TO_MANA` (0.4).
- Nhảy kép tốn `combat.doubleJumpMana` (mặc định 8).
- `SyncStatsPacket` chỉ còn mana và mana tối đa. Protocol "7".

## 11. Bản 0.17.0: phối hợp nguyên tố (`spell/ElementReactions`)
- 34 nguyên tố chia thành 10 hệ: Hỏa, Thủy, Băng, Lôi, Thổ, Phong, Mộc, Quang, Ám, Huyền. Gõ `/elm combo` để xem nguyên tố nào thuộc hệ nào.
- **Dấu hệ**: mỗi lần trúng chiêu, kẻ địch mang dấu hệ của chiêu đó trong 5 giây.
- **Phản ứng**: chiêu của hệ khác đánh vào kẻ địch đang mang dấu sẽ gây phản ứng một lần và xoá dấu. Mỗi kẻ địch phản ứng tối đa một lần mỗi 0,75 giây.

| Phản ứng | Hệ | Hiệu quả |
|---|---|---|
| Hơi Nước | Hỏa + Băng | +50% sát thương, đám hơi làm mù và chậm kẻ địch xung quanh, rã băng và dập lửa |
| Sôi Sục | Hỏa + Thủy | +60% sát thương, làm yếu 4 giây |
| Điện Giật Lan | Thủy + Lôi | +30% sát thương, choáng, điện lan sang 5 kẻ địch gần đó (50% sát thương) |
| Đóng Băng | Thủy + Băng | đóng băng 2,5 giây, +20% sát thương |
| Nổ Plasma | Hỏa + Lôi | +30% sát thương, nổ hất văng kẻ địch xung quanh (60% sát thương) |
| Băng Giòn | Băng + Lôi | +40% sát thương, làm chậm mạnh 3 giây |
| Cháy Rừng | Hỏa + Mộc | cháy 6 giây, lửa lan sang kẻ địch gần đó |
| Bùn Lầy | Thổ + Thủy | chậm rất mạnh 3 giây, trói chân 1 giây |
| Địa Từ | Thổ + Lôi | +25% sát thương, choáng 1,25 giây |
| Lốc Cuốn | Phong + Hỏa/Thủy/Băng/Lôi/Mộc | gió cuốn hệ kia sang 5 kẻ địch gần đó (40% sát thương) và để lại dấu của nó |
| Bão Cát | Thổ + Phong | +30% sát thương, làm mù kẻ địch xung quanh |
| Sinh Trưởng | Mộc + Thủy | người dùng hồi máu bằng 20% sát thương, trói chân 1,5 giây |
| Nhật Thực | Quang + Ám | +80% sát thương, làm mù 2 giây |
| Héo Úa | Mộc + Ám | +20% sát thương, khô héo 4 giây |
| Cộng Hưởng | Huyền + bất kỳ | +35% sát thương, giữ nguyên dấu cũ |

- **Khắc chế**: chiêu đánh vào kẻ địch có hệ mà nó khắc thì x1,25 sát thương, bị khắc thì x0,8. Hỏa khắc Băng, Mộc. Thủy khắc Hỏa, Thổ. Băng khắc Thủy, Phong. Lôi khắc Thủy, Phong. Thổ khắc Hỏa, Lôi. Phong khắc Thổ. Mộc khắc Thủy, Thổ. Quang và Ám khắc nhau. Huyền khắc Quang, Ám.
- Hệ của người chơi là hệ của chiêu vừa dùng trong 10 giây gần nhất (không dùng chiêu thì không có hệ). Một số quái có hệ cố định: blaze, magma cube, ghast, strider là Hỏa; stray, người tuyết, gấu bắc cực là Băng; drowned, guardian, mực là Thủy; enderman, endermite, shulker, rồng Ender là Huyền; quái undead còn lại là Ám.
- Mạng: mỗi phản ứng gửi một gói `SpellFxPacket.FX_REACTION` (protocol "14"); máy chơi vẽ hai vụ nổ (hệ của chiêu và hệ của dấu) và tên phản ứng bay lên trên đầu mục tiêu (`client/fx/ReactionLabels`). Dấu và hệ người chơi lưu trong persistent data của thực thể, không có map tĩnh.

## 12. Bản 0.18.0: phát triển nhân vật (`spell/Mastery`, tab Thông Thạo của bảng K)
- **Cấp thông thạo** riêng cho từng nguyên tố, 0 đến 10. Điểm thông thạo: mỗi đòn trúng 1 đến 8 điểm (theo sát thương), hạ gục +15, hạ boss +150, gây combo +4. Mốc điểm: 100, 250, 450, 700, 1000, 1400, 1900, 2500, 3200, 4000. Mỗi cấp +2% sát thương cho chiêu của nguyên tố đó (cấp 10: +20%).
- **Cây kỹ năng**: 3 tầng, mở ở cấp 3, 6, 9; mỗi tầng chọn 1 trong 2 (miễn phí, đặt lại cả cây tốn 2 Kim Cương).
  - Tầng 1: Tiết Kiệm (-20% mana) hoặc Nhanh Tay (-15% hồi chiêu).
  - Tầng 2: Cường Lực (+10% sát thương) hoặc Xúc Tác (combo do nguyên tố này gây ra mạnh hơn 50%, dấu hệ giữ 8 giây).
  - Tầng 3: Bạo Kích (20% khả năng x1,6 sát thương) hoặc Hút Máu (hồi 5% sát thương gây ra).
- **Thức tỉnh** ở cấp 10, tốn 10 Kim Cương: +15% sát thương, -10% mana và hồi chiêu cho mọi chiêu của nguyên tố đó; tên nguyên tố có dấu ★.
- Lệnh thử: `/elm mastery <nguyên tố> <cấp>` (op).
- Dữ liệu lưu trong capability (`Mastery` trong NBT), gửi về máy chơi khi lên cấp, chọn kỹ năng, và tối đa 3 giây một lần khi điểm thay đổi. Không thêm gói mạng mới (dùng `ProgressionActionPacket` với 3 hành động mới), nên protocol vẫn "14".

## 13. Bản 0.19.0: khám phá (`explore/`: boss, đền, vật phẩm hiếm)
- **Đền Nguyên Tố** (`TempleStructure`, `TemplePiece`): công trình 13x13 dựng bằng code (không dùng file NBT), sinh ngẫu nhiên trên đất khô, khá bằng phẳng ở Overworld (`structure_set` random_spread, spacing 24, separation 8, tối đa 5 vị trí thử quanh mỗi điểm). Nguyên tố của đền theo biome: sa mạc, badlands là Lửa; tuyết là Băng; đầm lầy, bờ biển, sông là Nước; rừng tối và biome "spooky" là Bóng Tối; núi là Đất hoặc Gió; rừng là Thiên Nhiên; đồng bằng, savanna là Bão Sét hoặc Ánh Sáng; 1/8 đền là nguyên tố ngẫu nhiên. Vật liệu xây theo hệ (Hỏa: đá đen và magma, Thủy: prismarine, Huyền: purpur và thạch anh tím...). Có 8 cột, đèn trên đỉnh cột, bệ giữa với Tế Đàn và 2 rương (`loot_tables/chests/elemental_temple`). Tìm bằng `/locate structure elementalbg:elemental_temple`.
- **Tế Đàn Nguyên Tố** (`ElementAltarBlock`, `AltarBlockEntity`): không phá được ở chế độ sinh tồn, không rơi đồ. Chuột phải để đánh thức Hộ Vệ của đền. Hộ Vệ còn sống thì tế đàn không triệu hồi thêm; sau mỗi lần triệu hồi tế đàn nghỉ 1 ngày Minecraft (20 phút).
- **Hộ Vệ Nguyên Tố** (`GuardianEntity`): boss 400 máu, giáp 10, kháng đẩy lùi, thanh máu boss màu theo hệ. 10 loại: Lửa, Nước, Băng, Bão Sét, Đất, Gió, Thiên Nhiên, Ánh Sáng, Bóng Tối, Không Gian. Mang hệ của nguyên tố (bảng khắc chế và combo áp dụng lên nó). Đòn:
  - cận chiến 10 sát thương;
  - Giáng Đòn: đánh dấu vòng tròn dưới chân tối đa 3 người chơi, 0,9 giây sau tia chiêu tối thượng của nguyên tố đó giáng xuống (9 sát thương, bán kính 3);
  - Sóng Nổ quanh mình (10 sát thương, bán kính 7, hất văng);
  - Tia Nối tới mục tiêu (7 sát thương);
  - mỗi đòn phép kèm hiệu ứng của hệ (Hỏa đốt, Băng làm chậm và đóng băng, Lôi choáng, Mộc trói, Quang làm mù, Ám làm héo, Huyền gây chóng mặt...).
  - Dưới 50% máu ra đòn nhanh hơn (2 giây thay vì 3,25 giây).
  - Rơi: 1 Lõi Nguyên Tố của nó, 3 đến 5 Kim Cương Nguyên Tố, 10 đến 20 Mảnh, 25% Ngọc Cộng Hưởng. Hạ Hộ Vệ được +150 điểm thông thạo như boss.
- **Lõi Nguyên Tố** (`ElementCoreItem`): chuột phải để mở khóa nguyên tố đó kèm đủ chiêu nếu chưa có; nếu đã có thì +800 điểm thông thạo nguyên tố đó.
- **Ngọc Cộng Hưởng** (`ResonanceGemItem`): cầm ở tay trái thì +10% sát thương mọi chiêu (cộng vào `Mastery.damageFactor`). Có trong rương đền (khoảng 1/7 mỗi rương) và từ Hộ Vệ.
- Lệnh thử: `/elm boss <nguyên tố>` (op) gọi Hộ Vệ trước mặt; trứng Hộ Vệ trong tab sáng tạo cho nguyên tố ngẫu nhiên.
- Hiệu năng: AI chạy trên máy chủ, mỗi đòn phép gửi một gói hiệu ứng có sẵn (`SpellFxPacket`), tối đa 3 điểm giáng đòn lưu trong chính thực thể. Không có gói mạng mới, protocol vẫn "14".

## 14. Bản 0.20.0: làm lại chiêu, triệu hồi, hậu quả, cộng hưởng địa hình, Cẩm Nang
- Kích thước và thời gian: `spell/Spell` (`sizeBoost`, `radiusCap`, `slotSize`, `slotDuration`). Chiêu 5 và 6 to và lâu hơn.
- Triệu hồi: `spell/SummonRole` (vai trò theo kiểu chiêu), `spell/Summons` (gọi khi tung chiêu, tối đa 4 nhỏ + 1 hóa thân), `entity/SpellSummonEntity` (1 thực thể mỗi linh thú; quỹ đạo dùng bảng sin/cos dùng chung cho server và client). Sát thương phụ qua `SpellDamage.hurtSecondary` (không gây hậu quả, nổ lan hay cơ chế trúng đòn).
- Hậu quả (giai đoạn 4): `spell/Aftermath` (bể cố định 128 bản ghi, không thực thể, quét mỗi 10 tick), `spell/ElementNature` (17 kiểu đặc tính tự nhiên), vẽ bằng `client/vfx/NaturePainter`. Gói `SpellFxPacket` thêm FX 9 đến 13.
- Cộng hưởng địa hình: `spell/TerrainResonance` (phân loại block thành bit một lần, mỗi nguyên tố cộng bit của mình + luật nơi chốn), mức lưu tạm trong capability, đồng bộ bằng `SyncResonancePacket` khi đổi. Tác dụng trong `Mastery.damageFactor` và `Mastery.cooldown`.
- Cẩm Nang: `client/gui/GuidePanel` (tab 4 của bảng K). Nội dung tĩnh ở khóa ngôn ngữ `guide.elementalbg.<chương>.<n>` ("#" tiêu đề, "-" gạch đầu dòng, "!" mẹo); Bách khoa chiêu và danh sách cộng hưởng dựng từ dữ liệu game.
- Lệnh: `/elm resonance`, `/elm summons clear`, `/elm awaken <id>` (op). Protocol "15".

## 15. Bản 0.21.0: cân bằng lại, thông thạo cấp 100, 3 nguyên tố khởi đầu
- `spell/SpellBalance`: hồi chiêu chuẩn theo ô (`COOLDOWN`, tick) và bảng hệ số sát thương từng chiêu (`FACTOR`, giữa `// BEGIN GENERATED` và `// END GENERATED`). Hệ số nhân vào mọi đòn trong `SpellDamage.hurt`, và `Spell.getShownDamage()` hiện số đã nhân trong bảng K và Cẩm Nang.
- Cách tạo lại bảng: chạy `/elm bench` (khoảng 35 phút cho 204 chiêu, thông thạo và linh thể tắt khi đo), rồi chạy `python3 tools/balance021.py run/elm_bench.csv src/main/java/com/placeholder/modid/elementalbg/spell/SpellBalance.java balance.md`. Điểm = sát thương bia chính + 15% sát thương lên 4 bia phụ. Mỗi ô nhắm tới trung vị của ô đó nhân hệ số bậc hiếm (1,00 / 1,05 / 1,12 / 1,20 / 1,30). Ultra nhắm ít nhất x1,4 Ultimate. Hệ số kẹp trong 0,55 đến 1,8, chiêu di chuyển và khiên chỉ bị giảm.
- `capability/ElementalProgression`: `MASTERY_MAX_LEVEL = 100`, xp tích luỹ `40 * L^1.5`, tầng kỹ năng `MASTERY_TIER_LEVEL = {20, 50, 80}`, mốc chiêu `SPELL_MASTERY_LEVEL = {0, 3, 8, 15, 30, 50}`, `RARE_TOTAL_LEVEL = 40`, `SUPERIOR_TOTAL_LEVEL = 120`, `FUSION_PARENT_LEVEL = 15`.
- `ProgressionActions.grantRandomStarter`: 3 nguyên tố ngẫu nhiên (Khởi Đầu và Cơ Bản), lắp vào ô 1 đến 3.
- `SpellSummonEntity.offset()`: đội hình hai bên theo hướng đầu; `VfxManager.summonFade` làm mờ linh thể gần tâm ngắm. `client/vfx/ThickSink` làm dày đạn và tia.
- Protocol mạng "16".

## 16. Bản 0.22.0: HUD chiến đấu mới, banner Ultra, màn bật combat, thế giới phản ứng, âm thanh theo nguyên tố
- `client/ElementalBGClientConfig`: file `elementalbg-client.toml` (chỉ máy chơi). `[hud]`: `layout` (HORIZONTAL / VERTICAL), `scale` (0,5 đến 2), `offsetX`, `offsetY`, `theme` (ELEMENT / GOLD / OBSIDIAN), `readySound`. `[cinematic]`: `ultraBanner`, `ultimateDim`, `powerUpScene`. Tab Cài Đặt của bảng K (0.23.0) sẽ sửa các giá trị này.
- `client/hud/SkillBar`: thanh chiêu khi bật combat mode (thay hotbar, thanh kinh nghiệm và thanh nhảy ngựa). `HudDraw` vẽ hình bằng tam giác POSITION_COLOR (tắt cull) và ảnh `textures/gui/hud/*.png` (tạo bằng `tools/generate_hud_textures.py`). `HudFx` giữ trạng thái hoạt ảnh theo tick (bấm phím, hồi xong, thiếu mana, mana tụt chậm, bật/tắt combat).
- `client/hud/CinematicHud`: tối màn có viền tối (`dim`) và banner Ultra (`ultraBanner`, 58 tick), vẽ ở overlay `cinematic` trên cùng. `VfxManager.ultimateCinematic` gọi khi nhận `FX_CHARGE` của chiêu 5 hoặc 6.
- Gói `SpellFxPacket` mới: `FX_AURA_SCENE = 14` (`spell/CombatFlair.onCombatMode`, chặn lặp 3 giây), `FX_SLASH = 15` (`CombatFlair.onAttack`, `AttackEntityEvent` khi combat mode bật), `FX_GRASS_FIRE = 16` (`WorldReactions`). Nguyên tố dùng cho cảnh và nhát chém là nguyên tố có nhiều chiêu nhất trong bộ chiêu.
- `client/vfx/AuraScenes` (17 cảnh theo `ElementNature`, 84 tick: tụ lực 18 tick, bùng nổ, cảnh lớn bán kính 6,5 ô, tan thành khối pixel), `client/vfx/FlairPainter` (nhát chém, lửa cháy cỏ).
- `client/fx/ElementSounds`: mỗi nature có 4 bộ âm (CAST, IMPACT, SLASH, POWER), mỗi bộ chồng 2 âm vanilla với cao độ riêng. `ClientSpellFx.playSound` chồng lên âm chung của mod.
- `spell/WorldReactions` (máy chủ, mọi block đi qua `TerrainManager`, cần `terrainEffects = true`): băng đóng mặt nước 20 giây (FROST, tối đa 80 block, chặn lặp 0,5 giây), bộ chiêu có Băng thì đi trên nước khi bật combat (băng vỡ dần kiểu vanilla), lửa lan trên cỏ (BLAZE/MAGMA, không đặt block lửa, cây cỏ nhỏ cháy mất rồi mọc lại sau 30 giây, đốt kẻ địch đứng trên cỏ trong vòng lửa, tối đa 24 đám cháy), Bão (THUNDER) mạnh x1,25 khi mưa và x1,4 khi giông kèm một tia sét, Đất (`earth`) dựng tường 5x3 sau lưng kẻ địch 8 giây (chặn lặp 3 giây, bỏ qua ô có người).
- Protocol mạng "17".

## 17. Bản 0.23.0: bảng K làm lại
- `client/gui/UiKit`: bộ vẽ của bảng K (khung vát góc có gradient, thẻ, vòng tròn, đĩa, biểu đồ radar, đường nét đứt, thanh tiến độ, vòng lan khi bấm, công tắc, biểu tượng 5 tab). Mọi hình vẽ bằng tam giác qua `HudDraw`, mỗi lần gọi một lô riêng nên chữ vẽ xen giữa vẫn đúng thứ tự.
- `client/gui/FancyButton` (kế thừa `Button`): kiểu PRIMARY (vàng), SECONDARY (viền), DANGER (đỏ), ACCENT (tím), PERK (nút cây kỹ năng, `selected` là nhánh đã chọn), ROUND (nút + tròn). Có trạng thái thường, rê chuột, nhấn (lún 1 px trong 120 ms), khoá; vòng lan từ chỗ bấm 320 ms; tiếng click cao độ theo kiểu (vàng, tím và tròn thêm tiếng chuông thạch anh).
- `ElementMenuScreen`: 5 tab (thêm `TAB_SETTINGS = 4`), vạch vàng trượt theo tab, nội dung trượt 18 px và hiện dần trong 220 ms. Độ rộng tab tự co theo ngôn ngữ và ví (ẩn biểu tượng khi chật). Màn hình thấp hơn 268 px hoặc hẹp hơn 406 px thì cả bảng thu nhỏ theo tỉ lệ, chuột được quy đổi lại.
- Tab Nguyên Tố: lưới theo hàng bậc (8 ô một hàng), bộ lọc Tất cả / Đã có / Ghép được (ô không khớp bị làm mờ, không đổi chỗ), thẻ nguyên tố có cấp thông thạo, 6 thẻ chiêu có mana và hồi chiêu.
- `StatsPanel`: radar 6 trục (4 chỉ số, thông thạo cao nhất trên 100, số nguyên tố đã có trên 34), hình dịu dần tới giá trị mới; rê chuột lên nút + thì hiện trước hình khi cộng 1 điểm.
- `MasteryPanel`: thẻ nguyên tố có vòng cấp (7 dòng, cuộn), vòng cấp lớn, cây kỹ năng nối nhánh (nhánh đã chọn sáng vàng).
- `SettingsPanel`: sửa `elementalbg-client.toml` ngay khi đổi (HUD thật đổi theo). Ảnh xem trước vẽ cả màn hình thu nhỏ và gọi `SkillBar.renderPreview`; kéo HUD đổi `offsetX/offsetY` (hít về 0 khi gần, luôn giữ HUD trong màn hình), thanh trượt cỡ 0,5 đến 2 (bước 0,05), 3 màu khung, 4 công tắc. Nút Lưu và lúc đóng bảng đều ghi file.
- `CasterPoses.onRenderTick` (gộp từ luồng Fix): khi đang có hoạt ảnh tung chiêu ở góc nhìn thứ nhất, thân người chơi được khoá theo hướng nhìn mỗi khung hình, nên tay không còn lắc trái phải.
- Không đổi gói mạng: protocol vẫn "17".

## 18. Bản 0.24.0: 3 bậc thức tỉnh và thử thách Bóng Nguyên Tố
- `capability/ElementalProgression`: mảng thông thạo mỗi nguyên tố thành `{xp, nhánh, bậc thức tỉnh 0..3, tick được thử lại}`. Save cũ (0/1) đọc thành bậc 0/1. `getAwakenTier/setAwakenTier`, `getTrialReadyTick/setTrialReadyTick`; `isAwakened` = bậc từ 1.
- `spell/Mastery`: `TIER_COST = {10, 25, 50}` Kim Cương, `TIER_DAMAGE = {0, .15, .25, .35}`, `TIER_SAVING = {0, .10, .15, .20}` (mana và hồi chiêu). Siêu Việt cần thêm `TRANSCEND_OTHER_AWAKENED = 2` nguyên tố khác đã thức tỉnh. `awakenBlocker` trả lý do chưa thử được (dùng cả ở máy chủ và nút trong bảng K). Nút Thức tỉnh / Giác ngộ / Siêu việt gọi `AwakeningTrial.start`.
- `trial/AwakeningTrial`: trừ Kim Cương, gọi Bóng cách 7 ô, vòng thử thách bán kính 28 ô, 3 phút. Ra ngoài vòng thì bị kéo về, quá 5 giây (hoặc xa hơn 16 ô ngoài vòng) là thua. Gục ngã, hết giờ, đổi chiều không gian, thoát game cũng là thua: `setTrialReadyTick(now + 24000)`. Trạng thái nằm trong persistentData (`elm_trial`), kiểm tra 2 lần mỗi giây. Người chơi trong thử thách chỉ chịu 40% lực đẩy (`SpellDamage.knockbackFrom/impulse`).
- `trial/ElementShadowEntity` (PathfinderMob, không lưu vào đĩa): mang skin chủ, màu tối, mắt sáng màu nguyên tố, thanh máu boss. Máu 120/200/300 theo bậc, cộng tới 40% theo độ hiếm. AI giữ khoảng 5 đến 12 ô, chém khi gần, lướt ngang, dịch chuyển về gần chủ khi kẹt hoặc mất tầm nhìn 3 giây. Tung chiêu thật của nguyên tố (ô 1 đến 4; Tối Thượng từ thử thách Giác Ngộ) qua `trial/ShadowPuppet` (FakePlayer mượn id của Bóng nên mọi VFX và thực thể chiêu bám vào Bóng). Sát thương chiêu x0,30/0,40/0,52 theo bậc. Không dùng chiêu lướt, khiên, Ultra và chiêu biến hình bản thân. Chiêu của Bóng không đổi địa hình (`TerrainManager.suppress`).
- Luật cho người thứ ba: chiêu của Bóng chỉ trúng chủ và quái (`DefaultElementalBGHooks`); chiêu và đòn của người khác đi xuyên Bóng. Đòn của Bóng được tính cho Bóng (không vướng luật PvP), không cho xp thông thạo.
- `trial/AwakenLooks` + gói `AwakenLookPacket` (protocol "18"): mỗi giây máy chủ chọn ngoại hình (nguyên tố chính của bộ chiêu nếu đã thức tỉnh, không thì nguyên tố có bậc cao nhất trong bộ chiêu, chỉ khi bật combat). Máy chơi: `client/render/AwakenEyesLayer` (mắt sáng, ảnh `textures/entity/awaken_eyes.png`), `client/fx/AwakenLookFx` (bậc 2 vệt hạt khi di chuyển, bậc 3 hào quang bốc lên và vòng dưới chân; tối đa 8 người trong 32 ô; hào quang của chính mình ẩn ở góc nhìn thứ nhất).
- Tab Thông Thạo: 3 ngôi sao bậc, tên bậc, nút đổi theo bậc kế tiếp kèm giá, gợi ý ghi luật thử thách, thưởng của bậc và lý do chưa thử được (kể cả thời gian chờ). Bấm nút thì bảng K đóng để vào trận.
- Lệnh: `/elm awaken <id> [bậc 0..3]`, `/elm trial <id>` (op, không tốn Kim Cương, bỏ qua thời gian chờ), `/elm trial reset`.

## 19. Bản 0.25.0: Cổng Nguyên Tố
- `gate/GateScheduler`: mỗi giây kiểm tra lịch (SavedData `elementalbg_gates` ở Overworld: tick đợt kế tiếp, đã báo trước chưa). Báo trước `GATE_WARNING_MINUTES`, mỗi đợt mở `GATES_MIN..GATES_MAX` cổng cho mỗi người chơi ở Overworld, cách 20 đến 40 ô, cách nhau ít nhất 10 ô, trên mặt đất khô, chênh độ cao tối đa 24 ô. `pickElement` ưu tiên nguyên tố chưa có, trọng số 50/30/15/6 theo bậc.
- `gate/ElementGateEntity` (`element_gate`): đồng bộ nguyên tố và thời gian sống, mỗi 4 tick kiểm tra người chơi trong bán kính 2,1 ô quanh tâm vòng. Danh sách UUID đã thua (tối đa 16). `client/render/ElementGateRenderer`: vòng xoáy 3 nhánh và viền sáng (RenderType lightning), biểu tượng nguyên tố quay về camera, cột sáng.
- `gate/GateRealm`: cõi `elementalbg:gate_realm` được tạo lúc `ServerStartedEvent` như MinecraftServer.createLevels (không phải datapack `dimension/`, nên không có cảnh báo Experimental và không ghi vào level.dat). Kiểu chiều `data/elementalbg/dimension_type/gate_realm.json`. 64 ô đảo cách nhau 512 khối ở y=100; ô dùng lại được xoá đảo cũ trước (`ArenaBuilder` tất định theo seed). `gate/GateStyle` màu trời, hạt thời tiết; `client/fx/GateRealmClient` hiệu ứng bầu trời qua `RealmEnvPacket` (protocol "19").
- `gate/GateDuel`: trạng thái trong persistentData (`elm_gate`, chỗ quay về `elm_gate_ret`). Gọi `ElementShadowEntity` ở chế độ cổng (`setGateMode`), bậc theo độ hiếm (`tierFor`). Thua khi rơi dưới đảo 8 ô, hết `GATE_DUEL_SECONDS`, Bóng biến mất, rời cõi, chết (huỷ cái chết, hồi tối thiểu 6 máu), thoát game. Giới hạn sát thương mỗi giây cho người đang đấu (cả thử thách thức tỉnh), 40% lực đẩy, chặn phần lực đẩy ra ngoài ở mép đảo, tắt sát thương đá magma trong cõi, cấm phá/đặt khối.
- `gate/GateHazards`: mỗi 90 đến 140 tick đánh dấu vòng ở chỗ người chơi, 30 tick sau giáng đòn theo nguyên tố.
- Lệnh: `/elm gate leave`, `/elm gate open [id]`, `/elm gate wave`, `/elm gate warn`, `/elm gate next`. Config: mục `gates`.


## 20. Bản 0.26.0: Lãnh Địa (chiêu thứ 7)
- `domain/DomainSkill`: phím 7 (ô `SLOT = 6`, `SpellCaster.tryCastSlot`). Mở khi có nguyên tố bậc Siêu Việt; nguyên tố = `ElementalProgression.domainElement` (NBT `Domain`, chọn qua `ProgressionActionPacket.DOMAIN_PICK`), nếu không thì nguyên tố dẫn đầu bộ chiêu, rồi nguyên tố Siêu Việt đầu tiên trong bộ. Hồi chiêu dùng khoá riêng `elm:domain` (4800 tick), 80 mana, bán kính 12, 15 giây. `Spell` của Lãnh Địa (chỉ số 6, không đăng ký) chỉ dùng để tính sát thương, trạng thái và màu; hiệu ứng hình mượn chiêu Tối Thượng của nguyên tố. Người mở được x1,2 sát thương chiêu khi đứng trong Lãnh Địa (`casterBonus`, persistentData `elm_domain_in`).
- `domain/DomainEntity` (`domain`, không lưu vào thế giới): dựng 30 tick, rồi va chạm Lãnh Địa khác (độ mạnh = thông thạo + bậc x10 + độ hiếm x8), sơn sàn qua `TerrainManager.enqueueSkin` (chỉ khối đặc, không block entity, độ cứng 0..30, có khôi phục), bắt tối đa 24 mục tiêu, vách đẩy vào/kéo lại, đòn chắc trúng mỗi giây và đòn đặc trưng mỗi 3 giây theo `ElementNature` (không hất văng, x0,5 lên người chơi). Sụp khi người mở chết, đổi chiều hoặc ra ngoài bán kính +1,5.
- Client: `client/render/DomainRenderer` (vỏ cầu 32x16 entityTranslucent + vân RenderType lightning, vân đặt trước vỏ tuỳ camera trong/ngoài), `client/fx/DomainClient` (màu và tầm sương mù khi camera ở trong), `domain/DomainFx` (hạt), `client/hud/DomainSlot` (ô tròn thứ 7, dùng cả trong bảng K). Bảng K: hàng VII, ô 7, thẻ Lãnh Địa và nút chọn ở `MasteryPanel`.
- Lệnh: `/elm domain pick|close|open [id]|resetcd`. Protocol "20".

## 21. Bản 0.27.0: VFX Trọng Lực làm lại
- Mẫu: "Dark Gravity Sphere" (three.js, MIT, 00GameDevs). Chỉ lấy họa tiết, màu và cách dựng hình; không chép mã.
- `client/vfx/GravityForms`: bảng màu (PRIMARY 0x8828F0, RIM 0xFF1FD4, CORE 0xF8ECFF, COOL 0x5E1AFF, WARM 0xFF1464, VOID 0x040108) và bộ họa tiết `sigil`, `darkSphere`, `crater`, `skyBeam`, `tendrils`, `pull`. Các hàm chiêu: `projectile`, `object`, `impact`, `circle`, `well`, `press`, `crush`, `crushImpact`, `meteor`. Gọi từ `ElementForms` (bay, vật cầm tay, trúng, khiên, lướt, bẫy, Nghiền Nát), `Batch3Forms` (Giếng, Ép, Thiên Thạch khi `st.id` là "gravity") và `ChannelTrail` (Cưỡi Đá).
- Quy tắc vẽ quả cầu: `McVfxSink` vẽ lớp alpha trước rồi mới tới lớp cộng sáng, nên quầng tím là shade alpha vẽ trước lõi đen; lớp cộng sáng chỉ là vòng rỗng, không phủ tâm. Quầng sáng lớn hướng camera nên giữ dưới khoảng 1,1 lần bán kính và đặt cao hơn mặt đất, nếu không sẽ cắt vào địa hình.
- Atlas: `tools/generate_vfx_atlas.py` dùng ô 128 px (atlas 1024x1024) và có thêm 5 hình `PENTACLE`, `RUNE_BAND`, `LIGHTNING_WEB`, `FISSURE`, `INK` (chỉ số 33 đến 37).
- `ClientSpellFx`: hạt bụi chung của Trọng Lực dùng màu PRIMARY/RIM. Màu nguyên tố trong `ElementRegistry` (HUD) không đổi. Protocol vẫn là "20".

## 22. Bản 0.27.1: Thiên Thạch Trọng Lực mới, Lodestone cho Trọng Lực
- `client/vfx/DoomsdayMeteorForms`: chiêu 6 theo mẫu Doomsday Meteor (MIT, 00GameDevs). Bảng màu ở đầu lớp (`HOT`, `MID`, `DEEP`, `MAGMA`, `CLOUD`...), đổi ở đó để đổi màu cả chiêu. Mốc thời gian theo `ZoneTimings3` (lơ lửng tới 30, chạm đất 50, sống 100); cầu lửa nổ chỉ là hình ảnh, ở `METEOR_LAND + DETONATE_AFTER`. Kích thước tính theo `boulderRadius(r)` như bản cũ (bán kính hiển thị của vùng là khoảng 46 ô nên cầu lửa bị giới hạn ở `size * 2.4`). Gọi từ `Batch3Forms` khi `st.id` là "gravity". `VfxManager` bỏ hào quang trời (`SkyStrikes`) cho chiêu này.
- `client/fx/GravityParticles`: lớp hạt Lodestone của Trọng Lực (luôn dùng, kể cả khi bật Photon). `ElementParticles` chuyển charge/release/trail/impact/hit/chain sang lớp này khi style là gravity; `VfxManager` gọi `GravityParticles.zone(...)` cho vùng Trọng Lực (theo shape, tuổi và thời gian sống). Hạt nổ một lần dùng vòng 32 ô theo id thực thể (không lưu dữ liệu người chơi). Mảnh đá dùng `LodestoneTerrainParticleOptions` với khối dưới đất (không có thì đá đen).
- Thử từng mốc thời gian: máy thử chạy chậm nên đã tạm khoá tuổi hiệu ứng bằng một file và kéo dài vùng; đã gỡ trước khi build.

## 23. Bản 0.27.2: Thiên Thạch Trọng Lực đẹp hơn
- Chiêu 6 Trọng Lực dùng 3 hình mới có đổ bóng sẵn trong atlas (ô 38 mây, 39 lửa cuộn, 40 tảng đá). Mây bão dày hơn, đá có gân dung nham, cầu lửa vàng cam có khối, khói đỏ chuyển dần sang muội.
- Hiệu ứng của mọi nguyên tố giờ vẽ sau mây và mưa, nên mây vanilla không còn đè lên.
- Lớp hạt Lodestone của Trọng Lực: tối đa 15 hạt mỗi hiệu ứng mỗi tick, không sinh hạt khi người chơi xa hơn 48 ô.
