# 第二类专属编号 769｜将纯预格式块的超宽长行测量为单行 Canvas 内容

- 日期：2026-12-28；基于 main 379294b45561264bbbba5470c241fb284c186181；承接任务768；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产测量链

- 当 HTML block 的所有可见内容都处于最深有效 white-space:pre 或 nowrap marker 下时，measured producer 按整块 Layout.getDesiredWidth 扩展 StaticLayout 的 line box（最大 32,768 px），使显式换行仍分行、超宽长行不被 viewport 强制折行。
- 混合 normal/pre 内容仍使用 viewport 宽度；如果 no-wrap 子段被迫折行则明确返回原有 unsupported reason，不能为了一个 pre 段把同一 HTML block 的普通段落也变成不换行。
- 含水平 leading margin、alignment/full-justify、任何 ReplacementSpan（包括图片/按钮/MathML 替换内容）等块暂不扩宽，继续安全回退；RTL paragraph direction、异常宽度/超过上限也回退。
- 扩宽只改变 StaticLayout 测量宽度，不插入正文字符；source/layout UTF-16 map、章节位置和 measured columns 的文字范围保持不变。

## 回归源码

- Producer instrumentation 将原任务767的超宽 <pre> 预期从错误自动折行/回退更新为 native 单行，断言 measured column 右边界超过 viewport。
- 新增混合 normal + 超宽 pre fixture，确保不能为 pre 扩宽整块后误取消 normal 段落换行；沿用 fitting pre/nowrap 与 UTF-16/TAB 回归。

## 边界

- 本项只解决纯 no-wrap block 的单行测量；章节级 Canvas 水平平移、横向手势、点击/选区/无障碍节点横向坐标已由后续任务770接入。
- 不支持的 mixed blocks/特殊水平布局仍走 WebView fallback；旧 renderer/WebView fallback 保留。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。