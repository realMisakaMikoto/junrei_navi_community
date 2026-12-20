# Transitous 使用记录

Transitous 是志愿者运营的免费服务。它的[使用要求](https://transitous.org/api/)包括：项目开源、非营利，使用正式的 API 地址和能说明身份的 User-Agent，并在界面上显示数据来源链接。用法可能带来较大负载时，建议提前联系维护者。

## 社区版怎么用

- 只调用 `https://api.transitous.org/api/v6/plan`，每段日本公交行程一次点对点查询；查不到车时放宽步行距离再查一次。
- **请求由每台用户手机直接发出**，没有中间服务器。
- User-Agent 是 `JunreiNaviCommunity/<版本>`，后面带本仓库的地址。
- 每台手机每秒最多开始 2 次查询，每天最多 200 次。
- 只在用户规划、手动刷新后续公交或恢复中断的行程时查询，公交行程不会自动重算。
- 使用 Transitous 的行程上显示「公共交通数据：Transitous 及其开放数据来源 · transitous.org」。

## 沟通情况

- 官方版的维护者在 2026-07-29 通过 Matrix 社区说明过官方版的用法，那时请求由手机直接发出。官方版 v0.4 起改由后端统一发出。记录在[官方仓库](https://github.com/realMisakaMikoto/junrei_navi/blob/main/docs/TRANSITOUS_CONTACT_RECORD.md)。
- 社区版改回由手机直接发出，总量随用户数增加，**还没有告诉 Transitous 维护者**。第一次公开发布前要说明上面的用法，并把对方提出的限制落实到代码和本文件。

每次发布前重新查看使用要求。
