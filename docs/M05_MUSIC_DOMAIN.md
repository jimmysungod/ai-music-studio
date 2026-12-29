# M05-01 · 從樂理到 Java 音樂資料模型

M05-02 至 M05-10 已實作音高、音高類別、時值、音符、休止符、拍號、單聲部小節、調性、三和弦與速度，其餘為設計稿。M04 的歌詞 API 保持原有契約。

## 一、先讀懂一小節

以 4/4 拍為例，每小節可容納四個四分音符。若每分鐘 120 個四分音符，每個四分音符長 0.5 秒。下表是節奏練習，時間位置從小節起點算，分數均以一個全音符為 1。

| 事件 | 起點 | 時值 | 結束 | 120 QPM 下的秒數 |
|---|---|---|---|---|
| 四分音符 | 0 | 1/4 | 1/4 | 0.5 |
| 八分休止符 | 1/4 | 1/8 | 3/8 | 0.25 |
| 八分音符 | 3/8 | 1/8 | 1/2 | 0.25 |
| 二分音符 | 1/2 | 1/2 | 1 | 1 |

總長一個全音符，耗時 2 秒。休止符佔用時間，下一個音要等到 3/8 才開始。若刪掉休止符，會少 1/8。速度變快只改變播放秒數，小節仍然完整。

### 音高與拼寫

音名 C、D、E、F、G、A、B 表示七種字母名稱。十二平均律下，從同八度 C 開始的半音偏移為 0、2、4、5、7、9、11。升記號加一個半音，降記號減一個半音。跨一個八度相差十二個半音。專案選用中央 C 寫作 C4，對應 MIDI 60，介面需註明此約定，避免不同軟體八度標示造成誤解。

`midiNumber = 12 × (octave + 1) + naturalOffset + accidentalOffset`

| 拼寫 | MIDI 編號 | 用途 |
|---|---:|---|
| C-1 | 0 | 下界 |
| C4 | 60 | 中央 C |
| C#4 | 61 | 與下一列同音異名 |
| Db4 | 61 | 保留降 D 拼寫 |
| B#3 | 60 | 升記號跨八度 |
| Cb4 | 59 | 降記號跨八度 |
| G9 | 127 | 上界 |
| Cb-1 | -1 | 超出下界 |
| G#9 | 128 | 超出上界 |

Pitch 表示實際拼寫，NATURAL 表示本位音。移調及記譜時另處理調號與小節內臨時記號。C#4 與 Db4 的 record 相等性應為 false，兩者的 MIDI 編號相等。只保存 MIDI 整數會丟失拼寫。只保存音名則無法指定八度。

### M05-02 · Java 音高介面

[Pitch](../backend/src/main/java/com/aimusic/backend/music/Pitch.java) 保留原始拼寫。NoteName.semitones() 表示相對同八度 C 的自然音半音數，Accidental.semitones() 表示額外偏移。以下示例假設已匯入 music 套件的三個型別。

```java
var sharp = new Pitch(NoteName.C, Accidental.SHARP, 4);
var flat = new Pitch(NoteName.D, Accidental.FLAT, 4);
sharp.toMidiNumber();          // 61
sharp.equals(flat);            // false
sharp.isEnharmonicWith(flat);  // true
```

相同拼寫不算異名。只比較發聲音高時可比較兩個 MIDI 編號。音名、升降記號或比較對象為 null 時拋出 NullPointerException。套用升降後越界拋出 IllegalArgumentException。B#-2 是合法的 0，Ab9 是不合法的 128。轉換方向為 Pitch 到編號，未實作反向拼寫或 MIDI 檔案匯出。見 [PitchTest](../backend/src/test/java/com/aimusic/backend/music/PitchTest.java)。

### 時值、拍號與速度

二分、四分、八分、十六分音符各為全音符的 1/2、1/4、1/8、1/16。附點把原時值乘以 3/2，附點四分音符為 3/8。三連音中的一個八分音符佔 1/12，三個合計 1/4。精確長度可以相同，連音組、連結線與符尾分組等記譜意圖仍需另存。

| 拍號 | 小節容量 | 常見分組（八分音符數） | 每分鐘 120 個四分音符時 |
|---|---|---|---|
| 4/4 | 1 | 2+2+2+2 | 2 秒 |
| 3/4 | 3/4 | 2+2+2 | 1.5 秒 |
| 6/8 | 3/4 | 3+3 | 1.5 秒 |

TimeSignature 保留原始分子與分母。只有計算容量時才約分。6/8 常以附點四分音符為一大拍，若每分鐘 80 大拍，換算為每分鐘 120 個四分音符。速度輸入須明示拍單位。內部統一用 QPM，秒數為 `全音符比例 × 4 × 60 ÷ QPM`。

### M05-03 · Java 時值介面

[NoteDuration](../backend/src/main/java/com/aimusic/backend/music/NoteDuration.java) 提供 WHOLE、HALF、QUARTER、EIGHTH、SIXTEENTH。of 接受兩個 long，直接建構時使用 BigInteger。兩者均自動約分。非正值拋出 IllegalArgumentException，null 拋出 NullPointerException。

```java
var quarter = NoteDuration.of(1, 4);
var eighth = NoteDuration.EIGHTH;
var sum = quarter.add(eighth);              // 3/8
var dotted = quarter.dotted();             // 3/8
var unit = eighth.triplet();               // 1/12
var group = unit.add(unit).add(unit);      // 1/4
boolean equal = sum.equals(dotted);        // true
boolean shorter = group.compareTo(sum) < 0; // true
```

運算不改寫原值。dotted() 在目前時值上增加一半，連續兩次會乘以 9/4，無法表示雙附點的 7/4。triplet() 回傳三連音中的單音時值。兩者都只保存結果長度，記譜來源需另存。見 [NoteDurationTest](../backend/src/test/java/com/aimusic/backend/music/NoteDurationTest.java)。

### M05-04 · Java 音樂事件

[MusicalEvent](../backend/src/main/java/com/aimusic/backend/music/MusicalEvent.java) 限定兩種不可變事件。Note 需要 Pitch 與 NoteDuration，Rest 只需要 NoteDuration。任一必填值為 null 時拋出 NullPointerException。以下以案例 A 示範休止如何影響時間位置。

```java
var pitch = new Pitch(NoteName.C, Accidental.NATURAL, 4);
List<MusicalEvent> events = List.of(
        new Note(pitch, NoteDuration.QUARTER),
        new Rest(NoteDuration.EIGHTH),
        new Note(pitch, NoteDuration.EIGHTH),
        new Note(pitch, NoteDuration.HALF));
var total = events.stream().map(MusicalEvent::duration)
        .reduce(NoteDuration::add).orElseThrow();
```

第三個事件從全音符的 3/8 處開始，總時值為 1/1。這裡的清單已知非空，空清單的 reduce 會傳回空 Optional。Measure 單獨處理空小節，不能用時值零建立休止符。見 [MusicalEventTest](../backend/src/test/java/com/aimusic/backend/music/MusicalEventTest.java)。

### M05-05 · Java 拍號介面

[TimeSignature](../backend/src/main/java/com/aimusic/backend/music/TimeSignature.java) 要求分子為正整數，分母為正且二進位表示只有一個 1。違反任一條件時拋出 IllegalArgumentException。此限制屬於本專案支援範圍。分母 1 可用，3/12 會在約分前被拒絕。

```java
var threeFour = new TimeSignature(3, 4);
var sixEight = new TimeSignature(6, 8);
boolean sameMeter = threeFour.equals(sixEight);                // false
boolean sameLength = threeFour.capacity().equals(sixEight.capacity()); // true
```

capacity() 以全音符為單位，4/4 得 1/1，6/8 得 3/4，12/8 得 3/2。寫出拍號時使用 numerator() 和 denominator()。兩個附點四分音符可填滿 6/8，但模型不強制事件分組。參見 [TimeSignatureTest](../backend/src/test/java/com/aimusic/backend/music/TimeSignatureTest.java)。

### M05-06 · Java 單聲部小節

[Measure](../backend/src/main/java/com/aimusic/backend/music/Measure.java) 在建構時透過 List.copyOf 保護事件順序與內容。拍號、清單或個別事件為 null 時拋出 NullPointerException。下例使用案例 C 的節奏。

```java
var pitch = new Pitch(NoteName.C, Accidental.NATURAL, 4);
var measure = new Measure(new TimeSignature(3, 4), List.of(
        new Note(pitch, NoteDuration.HALF),
        new Note(pitch, NoteDuration.QUARTER),
        new Note(pitch, NoteDuration.EIGHTH)));
var result = measure.validate();
// MEASURE_OVERFLOW，容量 3/4，總時值 7/8，超出 1/8，第 3 個事件首次超拍。
```

| Validation 欄位 | 語意 |
|---|---|
| status() | COMPLETE 對應下表 PASS，另有 MEASURE_UNDERFULL 與 MEASURE_OVERFLOW |
| capacity() | 拍號規定的完整小節時值 |
| totalDuration() | 所有事件含休止的總和，只有空清單回傳空 Optional，代表零 |
| difference() | 缺少或超出的正時值，方向由狀態判定。完整時為空，空小節則缺整個容量 |
| firstOverflowEvent() | 第一個使累積時值嚴格大於容量的事件，從 1 起算。其餘狀態為空 OptionalInt |

事件序號只在本小節內有效。後續若要顯示完整位置，呼叫端需另提供小節編號。案例 A 至 G 與其他邊界見 [MeasureTest](../backend/src/test/java/com/aimusic/backend/music/MeasureTest.java)。

### M05-07 · 無八度的音高類別

[PitchClass](../backend/src/main/java/com/aimusic/backend/music/PitchClass.java) 將七個音名和三種升降記號組成 21 種拼寫，分布於十二個半音位置。位置以 C 為 0，與調內的第幾級無關。C3、C4、C5 移除八度後都得到同一種拼寫。C# 和 Db 位置同為 1，equals 為 false，isEnharmonicWith 為 true。相同拼寫不算異名。

```java
var bSharp = new PitchClass(NoteName.B, Accidental.SHARP);
var c = new PitchClass(NoteName.C, Accidental.NATURAL);
bSharp.semitone();                             // 0
bSharp.isEnharmonicWith(c);                    // true
bSharp.atOctave(3).toMidiNumber();             // 60
bSharp.atOctave(4).toMidiNumber();             // 72
bSharp.atOctave(3).toPitchClass().equals(bSharp); // true
```

降 C 的半音位置為 11，Cb4 的 MIDI 編號為 59。toPitchClass() 不保留八度，還原時須自行提供原來的記譜八度。超出 MIDI 範圍時由 Pitch 拒絕。詳見 [PitchClassTest](../backend/src/test/java/com/aimusic/backend/music/PitchClassTest.java)。

### M05-08 · 主音、調式與調內音

主音是音階的起點。[Mode](../backend/src/main/java/com/aimusic/backend/music/Mode.java) 定義各音與主音相距的半音數。下表的相鄰間距包含第七音回到高八度主音的一步，偏移清單只列七個音。

| 調式 | 相鄰間距（半音） | semitoneOffsets() |
|---|---|---|
| MAJOR 大調 | 2、2、1、2、2、2、1 | 0、2、4、5、7、9、11 |
| NATURAL_MINOR 自然小調 | 2、1、2、2、1、2、2 | 0、2、3、5、7、8、10 |

[MusicalKey](../backend/src/main/java/com/aimusic/backend/music/MusicalKey.java) 的 scaleSemitones() 從主音開始，依音級順序回傳不可修改的清單。C 大調與 A 自然小調是關係大小調，半音位置集合相同，主音和順序不同。C 大調與 C 自然小調共用主音，後者的第三、六、七音各低一個半音。

```java
var key = new MusicalKey(new PitchClass(NoteName.G, Accidental.NATURAL), Mode.MAJOR);
key.scaleSemitones(); // [7, 9, 11, 0, 2, 4, 6]
key.contains(new PitchClass(NoteName.F, Accidental.SHARP));   // true
key.contains(new PitchClass(NoteName.G, Accidental.FLAT));    // true
key.contains(new PitchClass(NoteName.F, Accidental.NATURAL)); // false
```

判斷 C 是否在 G 大調時，Math.floorMod(0 - 7, 12) 得到 5，即第四音的偏移。已知 Pitch 可先呼叫 toPitchClass()。G 大調第七音通常寫作 F♯，G♭ 與它同音，因此也通過半音判定。contains 不負責決定記譜拼寫。調外音可作為創作選擇保留。主音、調式與候選音均不可為 null。

[MusicalKeyTest](../backend/src/test/java/com/aimusic/backend/music/MusicalKeyTest.java) 使用相鄰間距累加驗算 42 組主音拼寫與調式，再逐一檢查 21 種候選拼寫，共 882 組調內外判斷。

### M05-09 · 三和弦與轉位

[ChordQuality](../backend/src/main/java/com/aimusic/backend/music/ChordQuality.java) 保存相對根音的半音偏移。大三和弦為 0、4、7，小三和弦為 0、3、7。兩者五音都在根音上方七個半音，三音相差一個半音。Mode 描述音階，ChordQuality 描述單一和弦。

[Chord](../backend/src/main/java/com/aimusic/backend/music/Chord.java) 的兩參數建構式預設原位，第三個參數可指定低音。下例使用 A 小三和弦，半音位置越過 11 後回到 0。

```java
var a = new PitchClass(NoteName.A, Accidental.NATURAL);
var c = new PitchClass(NoteName.C, Accidental.NATURAL);
var chord = new Chord(a, ChordQuality.MINOR, c);
chord.chordSemitones(); // [9, 0, 4]
chord.contains(c);      // true
chord.inversion();      // Chord.Inversion.FIRST
```

| 和弦 | 低音 | 低音角色 | inversion() |
|---|---|---|---|
| Am | A | 根音 | ROOT_POSITION |
| Am/C | C | 三音 | FIRST |
| Am/E | E | 五音 | SECOND |

三種情況均保留根音 A，chordSemitones() 依根音、三音、五音回傳同一組位置。它不代表由低到高的實際演奏順序。和弦是否包含候選音只看相對半音位置，拼寫另由 record 保存。例如根音是 Db，低音為同音異名 C#，判定原位，兩種拼寫都保留。

D 在 C 大調內，卻不屬於 C 大三和弦。現階段 C/D 不屬於允許的轉位，會拋出 IllegalArgumentException。缺少必要物件或傳入 null 候選音會拋出 NullPointerException。見 [ChordTest](../backend/src/test/java/com/aimusic/backend/music/ChordTest.java)。

### M05-10 · 固定速度

`Tempo` 接受正整數 QPM。若時值為全音符的 n/d，`secondsFor` 計算 240n/(d × QPM) 秒。`eventSeconds` 同樣計算音符與休止符。

120 QPM 下，6/8 即使分為兩組附點四分音符，`capacitySeconds` 仍為 6 × 0.25 = 1.5 秒。`elapsedSeconds` 取小節驗證結果的實際總時值，空白為零，未滿不補拍，超量不截斷。分數加總後才用 DECIMAL128 做一次除法。

## 二、Java 模型與後續設計

下表整理 com.aimusic.backend.music 套件已實作的型別。核心不依賴 Spring、Ollama、Jackson 或前端。對外 JSON 格式待設計。

| 領域型別 | 表示與責任 |
|---|---|
| NoteName、Accidental | enum 表示固定集合。音名保存自然半音偏移，升降初版涵蓋 FLAT、NATURAL、SHARP |
| Pitch(NoteName name, Accidental accidental, int octave) | record 保存拼寫與八度。先用 int，若八度日後需要獨立運算再引入 Octave |
| NoteDuration(numerator, denominator) | 正有理數 record，以 BigInteger 精確約分和計算，拒絕非正值。累積位置另允許零 |
| MusicalEvent | sealed interface，提供 duration()。Note(Pitch pitch, NoteDuration duration) 和 Rest(NoteDuration duration) 兩個 record 實作 |
| TimeSignature(int numerator, int denominator) | 分子為正整數，分母先支援 2 的非負整數次方（1、2、4、8、16 等）。分組與容量分開處理 |
| Tempo(int quarterNotesPerMinute) | 正整數 QPM。輸出格式的精度和範圍另由轉換器檢查 |
| Measure(TimeSignature meter, List<MusicalEvent> events) | 單一旋律聲部，依序累加決定起點。List.copyOf 防禦性複製，事件本身也須不可變 |
| PitchClass(NoteName name, Accidental accidental) | 保留無八度的拼寫並計算半音位置，供調性與和弦使用 |
| MusicalKey(PitchClass tonic, Mode mode) | 主音與調式，支援 MAJOR、NATURAL_MINOR。調內判斷只回傳布林值 |
| Chord(PitchClass root, ChordQuality quality, PitchClass bass) | 根音、性質與低音。原位低音等於根音。大三和弦距根音 0、4、7 半音，小三和弦為 0、3、7。實際音域與排列另由配器決定 |

和弦符號不指定八度。和聲時間軸可用小節、偏移、時值及 Chord 表達，與旋律平行。三個和弦音同時持續四分音符時只佔 1/4，不可把三個音的時值串接。首版範例聚焦單聲部完整小節，弱起、跨小節延音、變拍與複音需要額外規則，尚未定案。

**設計取捨**　enum 適合固定音名，record 適合有組合及相等性需求的值。休止符獨立成型別可避免空音高與靜音混淆。以固定 tick 存時值容易播放，但受解析度限制。分數便於跨格式驗算，代價是要定義約分與精度處理。建議輸入 DTO 先限制數值大小，再進入領域層。

## 三、驗證流程與可驗算案例

1. 外部資料先檢查缺值、未知列舉、型別、數值範圍，再建立不可變值物件。音高計算使用寬型別避免整數溢位，MIDI 相容檢查要求 0 至 127，禁止默默截到上下界。
2. 從零開始逐一加上音符和休止符的正分數時值。以整數交叉相乘比較容量，避免浮點誤差。第一個超量事件回報 MEASURE_OVERFLOW，結尾不足回報 MEASURE_UNDERFULL。草稿可保留未滿小節，完整小節驗收需通過。
3. 分開記錄小節序號、事件序號、預期值、實際值與差額。畫面從 1 起算，結尾不足指向小節末端。非正時值先回報 INVALID_DURATION，避免後續衍生誤報。AI 可建議修正，補休止符或更動音高由使用者決定。

| 案例 | 拍號 | 事件時值（R 表休止） | 合計 | 預期 |
|---|---|---|---|---|
| A | 4/4 | 1/4 R1/8 1/8 1/2 | 1 | PASS |
| B | 4/4 | 1/4 1/8 1/2 | 7/8 | MEASURE_UNDERFULL，少 1/8 |
| C | 3/4 | 1/2 1/4 1/8 | 7/8 | MEASURE_OVERFLOW，事件 3 多 1/8 |
| D | 6/8 | 3/8 R3/8 | 3/4 | PASS |
| E | 3/4 | 1/4 1/4 1/4 | 3/4 | PASS |
| F | 4/4 | 1/12 1/12 1/12 3/4 | 1 | PASS |
| G | 4/4 | R1/1 | 1 | PASS |

另需負例涵蓋 0/4、1/0、負時值、非法拍號、空音高、未知升降記號。空小節在完整驗收時長度為零，與 G 的全小節休止不同。

## 四、歌詞如何連到旋律

M04 的 StructuredLyrics 仍只保存 title 及 sections，LyricSection 保存 type 和 lines。保留文字原貌，另建對齊關係。建議以作品版本、段落位置、行位置、音節或詞片段序號對應有序音符識別碼清單。相同副歌出現兩次時依段落位置區分。索引在同一版本內使用，插入或刪除後需重新驗證。

- 一行可以跨小節，一個音節可延伸到多個音符。休止符不能承載音節，無詞前奏可不建立對齊。
- 繁中漢字、英文音節與日文拍數需要不同切分方式。先由使用者核對，避免把字元數當音符數。
- 修改歌詞或移除音符時，標示失效關係，保留原稿。後續 M11 再確定永久識別碼與版本策略。

## 五、ABC 與 MIDI 邊界

依 [ABC 2.1 規格](https://abcnotation.com/wiki/abc%3Astandard%3Av2.1)，M09 轉換器規劃將拍號、單位時值、速度及調性分別寫入 M、L、Q、K。若 L 為 1/8，四分音符長度倍率為 2，八分休止符以 z 表示。轉換器負責八度、升降記號作用域、連音與歌詞對齊。M10 再用 ABCJS 驗證顯示及播放。

M11 可使用 [Java 21 Sequence.PPQ](https://docs.oracle.com/en/java/javase/21/docs/api/java.desktop/javax/sound/midi/Sequence.html) 規劃每四分音符 480 ticks。以 [MIDI 訊息](https://midi.org/summary-of-midi-1-0-messages) 的 Note On 和 Note Off 表達起訖。休止只推進時間，保留末尾休止對曲長的影響。

- ticks = 全音符比例 × 4 × PPQ。案例 A 的四個事件依序佔 480、240、240、960 ticks，共 1920 ticks。第三個事件從 tick 720 開始。
- 若結果非整數，例如 1/28 全音符在 PPQ 480 下，先調整解析度或回報無法精確表示，避免逐音捨入累積誤差。
- MIDI 編號無法還原同音異名。匯出驗收比較音高編號、事件起訖、速度與小節邊界。拼寫與歌詞關係以領域資料為準。

## 六、M05-11 驗收與 M06 前置條件

[MusicDomainAcceptanceTest](../backend/src/test/java/com/aimusic/backend/music/MusicDomainAcceptanceTest.java) 的三項案例均通過。

| 案例 | 驗收結果 |
|---|---|
| 案例 A 配 C/E | C、D、E 均在 C 大調內。D 可作旋律音，作為 C 大三和弦轉位低音則被拒絕。120 QPM 下完整小節為 2 秒。 |
| A 自然小調的 Am/C | C3 與 C4 相距 12 半音，移除八度後均對應第一轉位的低音。 |
| 6/8 草稿編輯 | 120 QPM 下依序為 0.75、1.5、1.75 秒。第三個事件超量 1/8，容量仍為 1.5 秒。 |

M06 可沿用 MusicalKey、Chord、TimeSignature 與 NoteDuration。現有 Chord 支援大小三和弦及轉位，未定義七和弦、減三和弦或和聲時間軸。Measure 只累加單聲部事件，不能直接承載同步和聲。

建議 M06-01 先決定每小節和弦數量、起點與時值表示法、可接受的和弦種類及調外音提示策略，再定義 JSON Schema、Java 驗證及錯誤位置。此提案尚未實作。
