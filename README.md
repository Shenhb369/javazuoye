# 单词背诵打卡系统

Java Swing 桌面学习工具，使用暖橙配色。应用包含今日背诵、生词复习、词库管理和打卡记录四个页面。内置 160 个单词，所有学习数据保存在本机。

## 运行

用 IntelliJ IDEA 打开项目根目录，选择 JDK 8 或更新版本作为 Project SDK，然后运行 `studywords.Main`。项目已将 `src/main/resources` 标为 Resources Root。

应用默认把数据保存到用户主目录下的 `.word-checkin`。第一次运行自动载入词库。试用时可在 IDEA 运行配置的 VM options 中指定独立目录。

```text
-Dwordcheckin.dataDir=demo-data
```

旧版数据首次在新版打开时会补入尚未收录的扩展词，保留已有释义、生词状态和打卡历史。

## 内置词库

保留原来的 32 个示例词，另从 ECDICT 官方项目的固定版本选入 128 个常用词。原始许可与选词说明随程序一同分发。[ECDICT 上游](https://github.com/skywind3000/ECDICT/tree/39cfb9672c0906b63569e0453c2e6abfb9ab182a)、[词库说明](src/main/resources/studywords/ECDICT-SOURCE.txt)、[MIT 许可原文](src/main/resources/studywords/ECDICT-LICENSE.txt)

## 演示

1. 在「今日背诵」将目标设为 10。查看第一张卡片的中文释义，选择「还没记住」。
2. 再完成 9 个不同的单词，查看「打卡记录」中的当天达标记录。
3. 关闭并重开应用。在「生词复习」查看先前标记的单词，也可核对词库和打卡记录。
4. 在「词库管理」新增或编辑词条，并试用英文和中文搜索。

每天按不同的词条计数，同一天重复复习一个词只计一次。达到目标会自动打卡。若今天仍未达标，连续天数从昨天往前计算。

## 项目结构

| 路径 | 内容 |
| --- | --- |
| `src/main/java/studywords/` | Swing 界面、词库与打卡逻辑、本地存储 |
| `src/main/resources/studywords/` | 内置词库、来源和许可 |

阅读源码可从 `Main` 开始，在 `StudyFrame` 中跟踪页面切换和卡片作答，再到 `StudyStore` 查看进度和打卡如何更新。
