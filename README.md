# AE Enchantment（AE 魔咒）

AE Enchantment 是一个面向 Minecraft 1.21.1 的 Applied Energistics 2（AE2）附属模组。它能把附魔书中的魔咒转换成点数存入 ME 网络，再用存下的点数给书添加魔咒或提升等级。

> 免责声明：本 Mod 使用了 AI 辅助开发

## 功能

- **魔咒终端**安装在 ME 线缆上，支持浏览、搜索和排序，列表按魔咒显示库存点数。
- **魔咒存储元件**有 1K、4K、16K、64K 和 256K 五档，类型上限均为 32。每点占 1 字节，每种魔咒另有固定的类型开销，实际可存的种数也受容量限制。
- **NeoECO AE 联动**提供 LE4、LE6 和 LE9 三档 ECO 魔咒存储元件，容量分别为 4、16 和 64 MiB，类型上限均为 128。
- **Apothic Enchanting 联动**会读取该模组配置的魔咒等级上限。未安装或读取失败时，使用魔咒自身定义的上限。

## 安装

| 依赖 | 版本 |
| --- | --- |
| Minecraft | 1.21.1 |
| Java | 21 |
| NeoForge | 21.1.265 起，低于 21.2 |
| Applied Energistics 2 | 19.2.20 起，低于 19.3 |

将 `aeenchantment-0.1.0.jar` 放入 NeoForge 实例的 `mods` 文件夹，并安装对应版本的 AE2 及其依赖。多人游戏需要在客户端和服务端都安装本模组。使用 ECO 元件时，还需安装 NeoECO AE 21.2.18 或更高的 21.2.x 版本及其依赖。

## 使用方法

以「锋利」为例，锋利 I、II、III 分别价值 32、64、128 点。给普通书添加锋利 I 消耗 32 点，从锋利 I 升到 II 再花 32 点，从 II 升到 III 再花 64 点。

## 从源码构建

使用 JDK 21，在仓库根目录运行 Gradle Wrapper。

```powershell
# Windows
.\gradlew.bat build
.\gradlew.bat runClient
```

```bash
# Linux / macOS
bash ./gradlew build
bash ./gradlew runClient
```

构建产物位于 `build/libs/aeenchantment-0.1.0.jar`。开发环境可用 `runServer` 启动专用服务端。运行任务追加 `-PwithCompat` 会加载 NeoECO AE 和 AE2 Wireless Terminals 及其所需的开发运行依赖。
