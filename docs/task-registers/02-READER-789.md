# 第二类专属编号 789｜修复盒模型 longhand 零值标记的声明顺序

- 日期：2026-12-28；基线 main：`06d043f45f0f1e9f32d87175565d608b0c3001a0`；承接任务788；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 根因与生产修复

- 复核任务788的 shorthand marker 清理链后，发现同一 parser 的六个非 trailing box longhand（margin/padding 的 left、top、bottom）没有像 right longhand 一样维护零值 no-op marker：零值声明没有被记录；零值后同属性出现非零值时也没有显式清除该属性 marker。这样 parser 的声明顺序状态不完整，且任务788对这六个属性的清理断言原先不能证明它们确实先产生过 marker。
- 现在六个 longhand 在值为零时记录对应 `CssDefaultNoOpSpan`；后续非零声明清除同属性 marker，并继续清除对应 margin/padding shorthand marker。实际几何值、四边累加、CSS 声明顺序和 UTF-16/source-layout map 不变。
- 与现有 margin-right/padding-right 分支保持一致：零值作为已识别的无几何声明保留 marker，非零值作为真实布局 span 接管。

## 回归

- parser instrumentation 明确断言六个 left/top/bottom longhand 的零值 marker 均真实存在。
- 增加零值后被非零同属性 longhand 覆盖的声明序列，断言旧 marker 清除，并检查合成左侧 inset 为最终值之和。
- 任务788的 shorthand 覆盖回归继续运行同一 parser 路径；现在先前六个 side no-op marker 不再是空断言。

## 验证边界

- 仅源码与 instrumentation 回归源码静态审查；未运行 Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/CI，未构建 APK。
- 不删除旧阅读器主体或 WebView fallback；未修改 workflow、未访问服务器、未修改原始 APK/原始数据。
