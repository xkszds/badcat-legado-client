### 第三类专属编号 490｜恢复验证 UI host 的前台 Activity 栈

- 日期：2026-12-23；承接记录 489；审查基线 main：`c5cd74530f231123e94b924ef88be6a9eec8c24e`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链：`BadcatApplication.onCreate()` 注册 `SourceVerificationUiHostLifecycle`；非 BaseActivity 的 AppCompatActivity 在 `onActivityResumed` 安装 host，`onActivityPaused/onActivityDestroyed` 清理；BaseActivity 自身在 `onResume/onPause` 安装/清理 host。
- 确认缺口：注册表只保存单个 `current`。当 BaseActivity A 仍处于可见/恢复状态，非 BaseActivity B 覆盖 host 后暂停，`clear(B)` 会把 current 置空，未恢复 A 的 host；之后书源验证码/浏览器验证请求会错误报 “host is not installed”。
- 修复：注册表改为按最近恢复顺序维护 host 集合；重复 install 同一 host 会移至栈顶，clear 只移除对应 host，移除顶层后自动恢复最近仍注册的 host。所有读写在同一锁内完成。
- 回归：新增覆盖 overlay 暂停后恢复底层 host、重复恢复不产生重复栈项的 JVM 测试；保留非 owner 清理与 host 不存在断言。
- 边界：只修改第三类宿主注册表及对应 App JVM 回归；未改 Legado 固定上游、书源请求/规则语义、工作流、超时限制或第二层范围。源码静态复核完成，Gradle/JUnit 尚未执行；本轮既有第一层授权可通过该真实 App 源码/测试改动触发唯一第一层 workflow 448736911，随后按精确 SHA 跟踪。不得把当前旧 SHA 的历史运行当作验证。
- 状态：SOURCE + REGRESSION UPDATED; CURRENT-SHA FIRST-LAYER VALIDATION PENDING.
