# CODEBUDDY

## Git 提交约定

每次 commit message 末尾空一行，必须追加以下尾注，不可省略：

```
Co-authored-by: CodeBuddy <noreply@codebuddy.ai>
```

创建 PR 时描述末尾加一行：`🤖 Generated with CodeBuddy`

### 兜底机制

尾注由 `.githooks/commit-msg` 自动补齐（重复提交不会叠加）。新克隆仓库启用方式二选一：

```sh
git config core.hooksPath .githooks
# 或
cp .githooks/commit-msg .git/hooks/commit-msg
```

多条尾注（如另有合作者/其他 AI）在同一区块内连续追加，尾注之间不留空行。
