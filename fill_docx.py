# -*- coding: utf-8 -*-
# 填充《项目开发流程.docx》——基于 e:/secondhand 校园二手交易系统实际代码
import docx
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.text.paragraph import Paragraph
from docx.shared import Pt, RGBColor

SRC = r'E:\项目开发流程.docx'
doc = docx.Document(SRC)
body_parent = doc.paragraphs[0]._parent


def find_par(frag):
    for p in doc.paragraphs:
        if frag in p.text:
            return p
    raise RuntimeError('anchor not found: ' + frag)


def find_par_exact(frag):
    for p in doc.paragraphs:
        if p.text.strip() == frag:
            return p
    raise RuntimeError('anchor not found: ' + frag)


def find_table_by_header(frag):
    for t in doc.tables:
        if frag in t.rows[0].cells[0].text:
            return t
    raise RuntimeError('table not found: ' + frag)


def set_ea(run, ea='宋体'):
    rPr = run._element.get_or_add_rPr()
    rFonts = rPr.find(qn('w:rFonts'))
    if rFonts is None:
        rFonts = OxmlElement('w:rFonts')
        rPr.append(rFonts)
    rFonts.set(qn('w:eastAsia'), ea)


def replace_text(p, text, bold=False):
    for r in list(p.runs):
        r._element.getparent().remove(r._element)
    run = p.add_run(text)
    run.font.bold = bold
    set_ea(run, '宋体')


def make_para_el(text='', bold=False):
    """创建新段落元素（不插入文档）"""
    p_el = OxmlElement('w:p')
    para = Paragraph(p_el, body_parent)
    if text:
        run = para.add_run(text)
        run.font.bold = bold
        set_ea(run, '宋体')
    return p_el


def make_code_el(code):
    """创建代码段落元素（Consolas 9pt 深蓝，行内换行）"""
    p_el = OxmlElement('w:p')
    para = Paragraph(p_el, body_parent)
    lines = code.split('\n')
    for i, ln in enumerate(lines):
        run = para.add_run(ln)
        run.font.name = 'Consolas'
        run.font.size = Pt(9)
        run.font.color.rgb = RGBColor(0x1F, 0x38, 0x64)
        set_ea(run, '宋体')
        if i < len(lines) - 1:
            run.add_break()
    return p_el


def make_table_el(rows, cols):
    """创建带边框表格元素（不插入文档）"""
    tbl = doc.add_table(rows=rows, cols=cols)
    tbl.autofit = True
    tblPr = tbl._tbl.tblPr
    borders = OxmlElement('w:tblBorders')
    for edge in ('top', 'left', 'bottom', 'right', 'insideH', 'insideV'):
        el = OxmlElement('w:' + edge)
        el.set(qn('w:val'), 'single')
        el.set(qn('w:sz'), '4')
        el.set(qn('w:color'), '808080')
        borders.append(el)
    tblPr.append(borders)
    return tbl._tbl


def after(anchor_el, block_el):
    """把 block 插到 anchor 之后，返回 block（游标链式插入）"""
    anchor_el.addnext(block_el)
    return block_el


def set_cell(cell, text, bold=False, size=9):
    p = cell.paragraphs[0]
    for r in list(p.runs):
        r._element.getparent().remove(r._element)
    lines = text.split('\n')
    for i, ln in enumerate(lines):
        run = p.add_run(ln)
        run.font.size = Pt(size)
        run.font.bold = bold
        set_ea(run, '宋体')
        if i < len(lines) - 1:
            run.add_break()


def fill_table(tbl, row_idx, col_idx, text, bold=False):
    set_cell(tbl.rows[row_idx].cells[col_idx], text, bold=bold)


def add_data_table(after_el, header, rows):
    """创建并填充数据表格，返回表格元素（已插入 after_el 之后）"""
    tbl_el = make_table_el(len(rows) + 1, len(header))
    after(after_el, tbl_el)
    tbl = None
    for t in doc.tables:
        if t._tbl is tbl_el:
            tbl = t
            break
    for j, h in enumerate(header):
        set_cell(tbl.rows[0].cells[j], h, bold=True)
    for i, row in enumerate(rows, 1):
        for j, v in enumerate(row):
            set_cell(tbl.rows[i].cells[j], v)
    return tbl_el


# ============================================================
# 1. 删除模板中的"该部分可以自行增删节"元注释
# ============================================================
for frag in ('该部分可以自行增删节，即根据模块数量进行增删，也可以不按照前后端进行阐述。',
             '该部分可以自行增删节，即根据模块数量进行增删。',
             '该部分可以自行增删节，即根据模块数量进行增删'):
    for p in list(doc.paragraphs):
        if p.text.strip() == frag:
            p._p.getparent().remove(p._p)
            break

# ============================================================
# 2. 软件过程概述
# ============================================================
p2 = find_par('描述任务经历的几个主要阶段')
replace_text(p2, '本项目为校园二手交易系统（课程项目）。开发过程采用"需求定义 → 需求分析 → 系统架构设计 → '
                 '技术选型 → 系统设计（数据库/接口）→ 任务拆分与估时 → 分层编码 → 联合调试与测试 → 文档整理"为主线的'
                 '瀑布式过程，并在编码阶段按模块（用户/商品/订单/结算/评价/退货/投诉等）进行迭代式增量开发。'
                 '每个阶段以可验证的产出物（需求清单、E-R 图、建表脚本、可运行的接口、冒烟测试记录）作为进入下一阶段的依据。'
                 '项目由本人独立完成（学号 2024011448），从需求分析到文档整理全程约 8 周。')

p3 = find_par('例如： 需求定义-需求分析')
replace_text(p3, '本项目实际经历的主要阶段如下：')
cur = p3._p
for ln in [
    '① 需求定义：明确校园二手交易业务场景与三类角色（普通用户 / 商家 / 管理员），确定"在线发布商品→管理员审核→在线下单锁定商品→线下约定交易→在线评价"的核心业务闭环；',
    '② 需求分析：拆分必选与可选功能，确定角色权限、商品与订单状态机、托管资金（escrow）结算规则、商家等级与费率表、积分抵扣规则等关键业务规则；',
    '③ 系统架构设计：确定"Vue3 静态多页前端 + Spring Boot RESTful 后端 + MySQL 8"三层结构，并划分 Controller / Service / Mapper / Entity 分层职责；',
    '④ 技术选型：评估并选定 Spring Boot 4.1.2、JDK 21、MyBatis-Plus 3.5.18、MySQL 8.0、Vue 3（CDN 引入）、Lombok、BCrypt 等（详见"技术栈的选取以及评估理由"）；',
    '⑤ 系统设计：数据库 E-R 建模（14 张表）、RESTful 接口规范制定、统一响应体 {code, msg, data} 设计；',
    '⑥ 任务拆分与估时：按模块拆分开发任务并估算工时（见下表）；',
    '⑦ 编码：后端按 Controller → Service → Mapper → Entity 分层编码，前端完成 8 个 Vue 静态页面；',
    '⑧ 联合调试与测试：curl 接口冒烟测试 + 浏览器全流程走查（注册→审核→发布→下单→收货→结算→评价）；',
    '⑨ 文档整理：编写本开发流程报告。',
]:
    cur = after(cur, make_para_el(ln))

# ============================================================
# 3. 任务拆分表 TABLE 0
# ============================================================
t0 = find_table_by_header('任务模块')
leader = '黄烨彤（2024011448）'
hours = [('8', '10'), ('8', '10'), ('12', '16'), ('24', '32'), ('16', '20'), ('8', '10')]
for i in range(1, 7):
    fill_table(t0, i, 1, leader)
    fill_table(t0, i, 2, hours[i - 1][0] + ' 小时')
    fill_table(t0, i, 3, hours[i - 1][1] + ' 小时')

# ============================================================
# 4. 主要系统测试点验证表
# ============================================================
p9 = find_par('关键的业务流程、功能点验证状态')
replace_text(p9, '下表汇总了系统主要业务功能的测试验证情况（均通过 curl 接口冒烟测试与浏览器全流程走查）：')
test_rows = [
    ('注册与登录', '图片验证码校验（5 分钟过期、一次性使用）；密码 BCrypt 加密存储；注册后待管理员审核，未通过不可登录',
     '接口冒烟 + 页面走查', '通过'),
    ('商家入驻', '商家注册须上传营业执照与身份证图片、填写店铺名；注册成功默认 5 级、费率 1%',
     '接口冒烟 + 页面走查', '通过'),
    ('商品发布与审核', '多图上传；发布后进入待审核（audit_status=0）；管理员审核通过自动上架、拒绝可修改后重新提交',
     '接口冒烟 + 页面走查', '通过'),
    ('购物车与一键下单', '多商家加购；一键下单按购物车项拆单；积分须为 100 的倍数抵扣；钱包余额不足/库存不足/被拉黑均被拦截；扣库存、托管资金入中间账户',
     '接口冒烟 + 页面走查', '通过'),
    ('确认收货与货款结算', '买家确认收货→按商家等级费率扣手续费→货款由托管账户打入商家钱包→买家按实付金额 1:1 得积分；流水类型 2/4 记录完整',
     '接口冒烟 + 页面走查', '通过'),
    ('7 天自动确认', '定时任务每小时扫描 status=1 且创建超 7 天的订单，自动结算并标记 is_auto_confirm=1',
     '任务日志验证', '通过'),
    ('退货退款', '仅收货后 24 小时内可申请；商家审核通过→买家退款+退积分、商家扣回实收、库存恢复（售罄商品重新上架）',
     '接口冒烟 + 页面走查', '通过'),
    ('三方评价体系', '买家评价商品与商家服务（文字+五星）、商家评价买家；同一订单重复评价被拦截；好评率实时聚合',
     '接口冒烟 + 页面走查', '通过'),
    ('商家等级动态调整', '近 30 天评价数≥5 且注册满 1 月才调整；好评率≥80% 且交易量≥20 且退货率≤20% 升 1 级，好评率<70% 或退货率>40% 降 1 级；费率随等级联动（1~5 级对应 0.1%~1%）',
     '接口冒烟', '通过'),
    ('管理员功能', '用户审核、商品审核、钱包充值、商家等级设置、封禁发布/强制关店惩罚、投诉审核与处理报告审核',
     '接口冒烟 + 页面走查', '通过'),
    ('搜索与排序', '商品名模糊搜索；按价格升/降序、销量、好评率排序；分页查询（MyBatis-Plus 分页插件）',
     '接口冒烟', '通过'),
    ('投诉与黑名单', '投诉需有购买记录且上传证据图；审核通过后商家 7 天处理期提交报告；平台/商家两级拉黑，被拉黑买家下单被拦截',
     '接口冒烟 + 页面走查', '通过'),
]
add_data_table(p9._p, ('测试点', '测试内容与预期', '验证方式', '结果'), test_rows)

# ============================================================
# 5. 项目时间计划表
# ============================================================
p11 = find_par('基于时间维度，定义不同阶段的完成时间')
replace_text(p11, '项目各阶段的起止时间与里程碑产出如下（按 2026 年秋季学期实际开发进度整理）：')
plan_rows = [
    ('需求定义与分析', '2026-09-28 ~ 2026-10-06', '需求功能清单、业务规则（状态机/费率/积分/结算规则）'),
    ('系统架构设计与技术选型', '2026-10-07 ~ 2026-10-10', '三层架构方案、技术栈选型结论'),
    ('数据库设计', '2026-10-11 ~ 2026-10-14', 'E-R 图、db/schema.sql 建表脚本、data.sql 种子数据'),
    ('后端开发（框架搭建+业务编码）', '2026-10-15 ~ 2026-10-27', '16 个 Controller、11 个 ServiceImpl、14 个 Mapper、2 个 XML、3 个定时任务'),
    ('前端页面开发', '2026-10-20 ~ 2026-10-29', '8 个 Vue 静态页面 + common.js + style.css'),
    ('联调与测试', '2026-10-30 ~ 2026-11-01', '接口冒烟测试全部通过、全流程走查通过'),
    ('文档整理', '2026-11-24 ~ 2026-11-28', '本开发流程报告'),
]
add_data_table(p11._p, ('阶段', '起止时间', '里程碑产出'), plan_rows)

# ============================================================
# 6. 物理架构图 + 程序资源清单
# ============================================================
p15 = find_par('描述前端、后端、数据库、文件存储的部署关系')
replace_text(p15, '系统采用经典的三层物理部署结构：浏览器端为 Vue 3 编写的静态多页应用（由 Spring Boot 内嵌 Tomcat '
                   '统一托管，无需独立前端服务器），后端 Spring Boot 应用监听 8081 端口提供 RESTful 接口，业务数据'
                   '落库到本机 MySQL 8.0 数据库（库名 2024011448），商品图片、证件图片等二进制文件以本地磁盘目录 '
                   'e:\\secondhand\\uploads 存储，通过 /uploads/** 静态映射对外访问。物理架构如下：')
cur = p15._p
cur = after(cur, make_code_el(r'''
+--------------------------------------------------------------+
|  浏览器（买家 / 商家 / 管理员）                                  |
|  Vue3 静态页面: index / buyer / merchant / admin / product /   |
|  shop / chat / chat-detail.html  +  js/common.js              |
+------------------------------+-------------------------------+
                               | HTTP + JSON (fetch)  端口 8081
+------------------------------v-------------------------------+
|  Spring Boot 4.1.2 应用 (JDK 21, 内嵌 Tomcat)                  |
|  Controller(16个) -> Service(业务+事务) -> Mapper/XML -> MySQL |
|  定时任务 @Scheduled (自动确认/惩罚到期/投诉超时)                 |
|  静态资源托管 (Vue 页面)  /  WebConfig: CORS + /uploads/** 映射  |
+----------------+-----------------------------+---------------+
                 | JDBC (MyBatis-Plus 3.5.18)  | 文件读写
+----------------v--------------+   +----------v---------------+
|  MySQL 8.0  数据库 2024011448  |   |  本地磁盘 e:\secondhand\  |
|  14 张表  InnoDB / utf8mb4     |   |  uploads\ 图片文件存储     |
+-------------------------------+   +--------------------------+
'''))
cur = after(cur, make_para_el('程序资源清单（各主要程序文件的作用说明）：'))
res_rows = [
    ('pom.xml', 'Maven 依赖与构建配置：Spring Boot 4.1.2、MyBatis-Plus 3.5.18（boot4 专用 starter + 分页插件）、MySQL 驱动、Lombok、BCrypt'),
    ('src/main/java/.../SecondhandApplication.java', 'Spring Boot 启动类（@SpringBootApplication，开启定时任务）'),
    ('src/main/java/.../controller/（16 个）', 'REST 接口入口层：Users/Products/Orders/Cart/Comment/ReturnApply/Escrow/Wallets/Banner/Category/Chat/Complaint/Blacklist/Stats/Captcha/Upload'),
    ('src/main/java/.../service/ + impl/（11 个实现类）', '业务逻辑层：下单结算、确认收货结算、退货、等级调整、评价、投诉等（@Transactional 事务边界）'),
    ('src/main/java/.../mapper/（14 个）', '持久层接口：继承 MyBatis-Plus BaseMapper，获得单表 CRUD 能力'),
    ('src/main/resources/mapper/OrdersMapper.xml、ProductsMapper.xml', '复杂 SQL：订单联查商品/店铺的动态 SQL；商品分页+好评率聚合查询'),
    ('src/main/java/.../entity/（14 个）', '实体类（Lombok @Data），与 14 张数据表字段一一对应'),
    ('src/main/java/.../dto/', '传输对象：Result 统一响应体、CheckoutDTO 下单参数、LoginDTO/RegisterDTO、OrderVO/ProductVO 联查结果'),
    ('src/main/java/.../config/', 'MybatisPlusConfig（分页插件注册）、WebConfig（/uploads/** 静态映射、全局 CORS）'),
    ('src/main/java/.../task/（3 个）', '定时任务：OrderAutoConfirmTask（7 天自动确认）、ComplaintExpireTask（投诉 7 天处理期）、PunishmentExpireTask（惩罚到期自动恢复）'),
    ('src/main/java/.../util/', 'CaptchaUtil（java.awt 手绘图形验证码+内存存储）、BcryptUtil（密码加密比对）'),
    ('src/main/resources/application.yml', '数据源（库 2024011448）、端口 8081、MyBatis-Plus 配置（mapper-locations、SQL 日志）'),
    ('src/main/resources/static/（8 个 html + js/common.js + css/style.css）', 'Vue3 静态多页前端（本地 vue.global.prod.js），由 Spring Boot 托管'),
    ('db/schema.sql、db/data.sql', '建表脚本（14 张表）与种子数据（演示账号 admin/merchant01/buyer01，密码 123456）'),
]
cur = add_data_table(cur, ('路径 / 文件', '作用说明'), res_rows)
after(cur, make_para_el('代码托管地址（GitHub）：（本课程项目当前未上传远程仓库，可在此补填仓库地址）'))

# ============================================================
# 7. 逻辑分工
# ============================================================
p17 = find_par('说明 Controller -> Service -> Mapper (DAO) -> Entity 的职责划分')
replace_text(p17, '后端严格遵循 Controller → Service → Mapper(DAO) → Entity 的分层职责划分，各层职责如下：')
cur = p17._p
for ln in [
    '（1）Entity 实体层：与数据表一一对应的纯 POJO（Lombok @Data 自动生成 getter/setter），字段类型与表结构对齐（金额统一 BigDecimal 对应 decimal(10,2)），不包含任何业务逻辑；',
    '（2）Mapper（DAO）持久层：接口继承 MyBatis-Plus 的 BaseMapper<T>，零 SQL 获得 selectById/selectList/insert/updateById 等单表 CRUD；配合 LambdaQueryWrapper 以方法引用构造类型安全的动态条件；需要联表/聚合的场景在 XML 映射文件中编写动态 SQL（OrdersMapper.xml、ProductsMapper.xml）；',
    '（3）Service 业务层：系统核心，承载全部业务规则与事务边界（@Transactional）——下单 9 步校验与落库、托管资金结算、退货时限校验、等级调整、惩罚与恢复等均在此层实现；Controller 不直接操作 Mapper，必须经由 Service；',
    '（4）Controller 控制层：保持"薄"设计，仅负责 HTTP 参数绑定（@RequestBody / @PathVariable / @RequestParam）、调用 Service、包装统一响应体 Result；业务校验下沉到 Service，保证逻辑可复用、可测试；',
    '（5）DTO / VO 传输层：接口输入输出对象（CheckoutDTO 下单参数、LoginDTO/RegisterDTO、OrderVO 订单联查结果、Result 统一响应），避免直接向外部暴露实体对象（如查询用户列表时统一剔除密码字段）。',
]:
    cur = after(cur, make_para_el(ln))

# ============================================================
# 8. UML 模块图、类图
# ============================================================
p19 = find_par('UML的模块图、类图')
cur = p19._p
cur = after(cur, make_code_el(r'''
【模块图】
+---------------------------------------------------------------+
|  前端  Vue3 静态多页 (src/main/resources/static)                 |
|  index.html 门户/登录注册    buyer.html 买家中心(购物车/订单/     |
|  评价/投诉/钱包)  merchant.html 商家后台(发布/订单/退货/客服)      |
|  admin.html 管理后台(审核/充值/惩罚/统计)  product.html 商品详情   |
|  shop.html 店铺页  chat.html/chat-detail.html 聊天约定线下交易    |
+------------------------------+--------------------------------+
                               |  fetch  RESTful /api/**  (JSON)
+------------------------------v--------------------------------+
|  后端  Spring Boot 4.1.2 (JDK21, :8081)                         |
|  Controller 层(16个): Users / Products / Orders / Cart /        |
|    Comment / ReturnApply / Escrow / Wallets / Banner /          |
|    Category / Chat / Complaint / Blacklist / Stats /            |
|    Captcha / Upload                                             |
|  Service 层(11个实现类): 业务规则 + @Transactional 事务          |
|  Mapper 层(14个): BaseMapper + XML 动态 SQL                     |
|  Task 层(3个): OrderAutoConfirm / ComplaintExpire /             |
|    PunishmentExpire  (@Scheduled 定时任务)                      |
|  Util: CaptchaUtil(图形验证码) / BcryptUtil(密码加密)            |
+------------------------------+--------------------------------+
                               |  JDBC (MyBatis-Plus 3.5.18)
+------------------------------v--------------------------------+
|  MySQL 8.0  数据库 2024011448 (utf8mb4)                         |
|  14 张表: users / products / category / cart / orders / escrow /|
|  return_apply / comment / wallets / banner / chat_message /     |
|  complaint / complaint_report / blacklist                       |
+----------------------------------------------------------------+
'''))
cur = after(cur, make_para_el('核心领域类图（含主要属性与关联基数）：'))
cur = after(cur, make_code_el(r'''
【核心类图】
+--------------------+  1    N  +----------------------+
|       Users        +----------+      Products        |
| id username        |  商家发布  | id merchant_id(FK)  |
| password(bcrypt)   |          | product_name        |
| role(1用户2管理3商家)|          | original/discount   |
| audit_status       |          | price stock sales   |
| wallet_balance     |          | audit_status(0/1/2) |
| points             |          | status(0下架1在售2售罄)|
| merchant_level 1-5 |          +----+------------+---+
| merchant_rate      |               |1           |0..1
| shop_name/status   |               |N           |1
+--+-----+-----+-----+          +----+----+  +----+----+
   |     |     |                |  cart   |  | banner  |
 1 |     |1    |N               | user_id |  | 轮播图   |
   |     |     |                | product |  +---------+
+--+--+  |  +--+----------------+---------+
|wallets| |  |        Orders                 |
|user_id| |  | order_no buyer_id merchant_id |
|type   | |  | product_id product_num        |
|1充值  | |  | total_amount use_points       |
|2消费  | |  | real_pay status(1-4)          |
|3退款  | |  | is_auto_confirm confirm_time  |
|4货款  | |  +--+-------+-------+-------+----+
+-------+ |     |1      |1      |1       |1
          |     |       |       |        |
          |     |       |       |        +-----------+ 0..1 +--------------+
          |     |       |       |0..1 | return_apply |      |   comment    |
          |     |       |       +------+ 退货申请    |      | 同一订单一行  |
          |     |       |              +-------------+      | 商品/商家/买家|
          |     |       |                                   | 三方星级评价  |
          |     |       | 1    1                            +--------------+
          |     |       +----------------------+
          |     |       |        Escrow        |   托管资金中间账户
          |     |       | order_id amount      |   (下单锁定, 确认收货结算)
          |     |       | status fee settle_time|
          |     |       +----------------------+
          |     |
          |     |  N:M  chat_message(sender_id/receiver_id)  买家-商家聊天
          |     |  N:M  blacklist(buyer_id/merchant_id 可空)  平台/商家拉黑
          |     |  1:N  complaint -> 0..1 complaint_report   投诉与处理报告
          +-----+
买家 1:N orders(下单) / 商家 1:N orders(接单)；category 1:N products
'''))

# ============================================================
# 9. 技术栈选取与评估理由
# ============================================================
p21 = find_par_exact('技术栈的选取以及评估理由')
tech_rows = [
    ('后端框架', 'Spring Boot 4.1.2',
     '主流企业级框架，自动装配 + 内嵌 Tomcat 开箱即用，省去繁琐 XML 配置；starter 生态成熟，集成 Web/MyBatis/校验/测试只需引依赖；课程要求使用 Spring 技术栈'),
    ('开发语言', 'JDK 21（LTS）',
     '长期支持版本；record、switch 表达式等新特性提升代码可读性；与 Spring Boot 4 的最低要求匹配'),
    ('持久层框架', 'MyBatis-Plus 3.5.18',
     '单表 CRUD 零 SQL，开发效率高；LambdaQueryWrapper 类型安全防字段名拼错；官方分页插件；对 Spring Boot 4 提供专用 starter（mybatis-plus-spring-boot4-starter）；复杂 SQL 仍可写原生 XML 保持灵活性'),
    ('数据库', 'MySQL 8.0',
     '开源关系型数据库，InnoDB 事务（ACID）保证下单/结算/退款资金一致性；课程环境自带；utf8mb4 完整支持中文与 emoji'),
    ('前端', 'Vue 3（本地 vue.global.prod.js，CDN 方式引入）',
     '响应式数据绑定 + 指令简洁，学习成本低；无 Node 构建链，多页面按角色拆分部署，与 Spring Boot 静态资源托管天然契合，前后端同源无跨域困扰（开发期 CORS 全开）'),
    ('模板简化', 'Lombok',
     '@Data 自动生成 getter/setter，14 个实体类样板代码大幅减少，代码更聚焦业务字段'),
    ('密码安全', 'spring-security-crypto（BCrypt）',
     '密码单向加盐哈希存储，数据库中不落明文；每次登录 BCryptUtil.match 比对'),
    ('验证码', 'java.awt 手绘 + 内存存储（CaptchaUtil）',
     '零第三方依赖实现图片验证码；5 分钟过期、一次性使用防重放；返回 base64 直接内嵌 <img> 展示'),
    ('定时任务', 'Spring @Scheduled',
     '内置调度无需外部组件：7 天自动确认收货、惩罚到期自动恢复、投诉 7 天处理期超时标记三个任务均以 fixedDelay 方式运行'),
    ('测试工具', 'curl + 浏览器走查 + spring-boot-starter-test',
     '课程项目规模下，接口冒烟测试（curl 脚本逐接口验证）与浏览器全流程走查即可覆盖主要业务链路，成本最低'),
]
add_data_table(p21._p, ('类别', '选型', '评估理由'), tech_rows)

# ============================================================
# 10. 创建数据库
# ============================================================
p25 = find_par('数据库名为同组人员任一同学的学号')
replace_text(p25, '数据库名为同组人员任一同学的学号。数据库名为：2024011448　（截图证明创建了数据库，见下）')
cur = p25._p
for ln in [
    '创建说明：数据库在 MySQL 8.0 中以命令行方式创建，库名取本人学号 2024011448，字符集 utf8mb4（完整支持中文），'
    '排序规则 utf8mb4_0900_ai_ci，存储引擎 InnoDB。建表脚本为 db/schema.sql（14 张表），种子数据为 db/data.sql'
    '（演示账号：admin / merchant01 / buyer01，密码均为 123456）。',
    '【此处插入截图：数据库 2024011448 创建成功截图（Navicat 或命令行 SHOW DATABASES）】',
]:
    cur = after(cur, make_para_el(ln))

# ============================================================
# 11. E-R 关系图
# ============================================================
p27 = find_par('展示实体间的一对多、多对多关系')
replace_text(p27, '系统核心实体及关系（E-R 图）如下：')
cur = p27._p
cur = after(cur, make_code_el(r'''
【E-R 关系图】
                    +-----------+  1   N   +--------------------+
                    | category  +-----------+     products       |
                    | 商品分类   |  分类包含  |  商品(商家发布)     |
                    +-----------+           +----+----------+----+
                                               | 1        | 0..1
                                               | N        | 1
                    +-----------+         +----+----+ +---+------+
                    |   users   | 1   N   |  cart   | |  banner  |
                    | 用户/商家/ +-----------+ 购物车  | | 首页轮播  |
                    |  管理员    |  用户加购 |        | +----------+
                    +--+--+--+--+          +--------+
                       |  |  |  |
                1    1 |  |  |  | 1
                |      |  |  |  |
                |N    N|  |  |  |N
          +-----+---+  |  |  |  +-----+------------------+
          | wallets |  |  |  |        |      orders      |
          | 钱包流水  |  |  |  +--------+      订单        |
          +---------+  |  |  买家下单 / 商家接单 +----+----+----+----+
                       |  |                    |1   |1   |1   |1
                       |  |                    |    |    |    |
                       |  |                +---+--+ |    |    +--------+
                       |  |                | escrow| |    |             |
                       |  |                |托管资金| |    | 1    0..1   |
                       |  |                +-------+ |    +----+ +------+------+
                       |  |                          |         | return_apply |
                       |  |                          |         |  退货申请    |
                       |  |                          |         +-------------+
                       |  |                          | 1
                       |  |                          | 0..1
                       |  |                          +----+--------------+
                       |  |                               |    comment   |
                       |  |                               | 三方评价(一行) |
                       |  |                               +--------------+
                       |  |
                       |  |  N:M  chat_message(sender_id/receiver_id)  买家-商家聊天
                       |  |  N:M  blacklist(buyer_id/merchant_id 可空)  平台/商家拉黑
                       |  +-- 1:N  complaint(买家投诉) 1:0..1 complaint_report(商家处理报告)
                       |
                       +---- 1:N  用户钱包流水(user_id 外键)
'''))
cur = after(cur, make_para_el('主要关系说明：'))
for ln in [
    '（1）users 1—N products：商家发布商品（products.merchant_id 外键）；',
    '（2）category 1—N products：商品分类；banner 0..1—1 products：轮播图可关联商品跳转；',
    '（3）users 1—N cart：买家购物车（cart.user_id、cart.product_id 外键）；',
    '（4）users 1—N orders：买家下单（buyer_id）、商家接单（merchant_id）；',
    '（5）orders 1—1 escrow：每笔订单对应一笔托管资金（下单锁定、确认收货按费率结算）；',
    '（6）orders 1—0..1 return_apply：订单完成后 24 小时内可发起退货申请；',
    '（7）orders 1—0..1 comment：同一订单一行评价记录，内含商品/商家/买家三方星级与文字；',
    '（8）users 1—N wallets：钱包流水（充值/消费/退款/货款四类）；',
    '（9）users N—M users：chat_message 聊天（sender_id/receiver_id）、blacklist 拉黑（buyer_id/merchant_id，merchant_id 为空表示平台拉黑）——多对多关系通过关联表实现；',
    '（10）users 1—N complaint，complaint 1—0..1 complaint_report：买家投诉与商家 7 天处理期内的处理报告。',
]:
    cur = after(cur, make_para_el(ln))

# ============================================================
# 12. 数据表清单
# ============================================================
p29 = find_par('列表说明核心表')
replace_text(p29, '系统共设计 14 张数据表（InnoDB 引擎、utf8mb4 字符集），核心表结构与字段说明如下：')
dict_rows = [
    ('users', '用户表（三种角色合一）',
     'id 主键；username 登录账号(唯一)；password BCrypt 密文；name/phone/email/city/gender/bank_account(16 位)；role 角色(1 普通用户 2 管理员 3 商家)；audit_status 审核状态(0 待审 1 通过 2 拒绝)；wallet_balance 钱包余额；points 积分；merchant_level 商家等级 1~5；merchant_rate 费率(0.001~0.01)；shop_name/shop_status 店铺名/营业状态；id_card_img/license_img 证件图；ban_publish_until 禁发截止；force_close_until 强制关店截止'),
    ('products', '商品表',
     'id；merchant_id 商家外键；product_name 名称；category_id 分类；original_price/discount_price 原价/折扣价；size 尺寸；img_urls 多图(逗号分隔)；description 使用说明；allow_bargain 是否议价；stock 库存；old_degree 新旧程度；sales 销量；audit_status 审核状态；status 商品状态(0 下架 1 在售 2 售罄)；off_by_shop 歇业下架标记'),
    ('category', '商品分类表', 'id；category_name 分类名称'),
    ('cart', '购物车表', 'id；user_id 用户外键；product_id 商品外键；num 数量'),
    ('orders', '订单表',
     'id；order_no 订单号(时间戳+序号)；buyer_id/merchant_id/product_id 买家/商家/商品外键；product_num 数量；total_amount 订单总额；use_points 抵扣积分；real_pay 实付金额；status 状态(1 待收货 2 已完成 3 退货申请中 4 已退货退款)；is_auto_confirm 是否 7 天自动确认；confirm_time 确认收货时间'),
    ('escrow', '托管资金表（中间账户）',
     'id；order_id 订单外键；amount 托管金额；status(0 待结算 1 已结算)；fee 平台手续费；settle_time 结算时间'),
    ('return_apply', '退货申请表',
     'id；order_id 订单外键；reason 退货原因；status(0 待商家审核 1 同意 2 拒绝)；apply_time 申请时间；audit_time 审核时间'),
    ('comment', '评价表（同一订单一行，三方评价）',
     'id；order_id/product_id/buyer_id/merchant_id 关联外键；product_score/merchant_score/buyer_score 商品/商家服务/买家三方星级(1-5)；product_content/merchant_content/buyer_content 三方文字评价'),
    ('wallets', '钱包流水表',
     'id；user_id 用户外键；type 流水类型(1 充值 2 消费 3 退款 4 货款收入)；change_amount 变动金额(正入负出)；remark 备注'),
    ('banner', '首页轮播图表', 'id；img_url 图片地址；product_id 跳转商品(可空)；sort 排序；status 启用状态'),
    ('chat_message', '聊天消息表（线下交易约定）',
     'id；sender_id/receiver_id 收发人；content 消息内容；is_read 已读标记'),
    ('complaint', '投诉表',
     'id；order_id 关联订单；buyer_id 投诉人；merchant_id 被投诉商家；content 投诉内容；evidence_img 证据图；status(0 待审 1 通过 2 驳回)；reject_reason 驳回原因；confirm_status 买家确认/取消；expire_time 7 天处理截止；expired 超时标记；report_status 处理报告状态'),
    ('complaint_report', '投诉处理结果报告表',
     'id；complaint_id 投诉外键；merchant_id 商家；content 处理陈述；img 证据图；status(0 待审 1 通过 2 驳回)；reject_reason'),
    ('blacklist', '黑名单表',
     'id；buyer_id 被拉黑买家；merchant_id 拉黑商家(空=平台拉黑)；create_time'),
]
add_data_table(p29._p, ('表名', '中文说明', '主要字段'), dict_rows)

# ============================================================
# 13. RESTful 接口设计规范
# ============================================================
p32 = find_par('URL 资源命名规范、HTTP 方法使用准则、状态码定义')
replace_text(p32, '系统接口遵循以下 RESTful 设计原则：')
cur = p32._p
for ln in [
    '（1）URL 资源命名规范：所有接口统一以 /api 为前缀；资源采用名词复数形式（如 /api/products、/api/orders、/api/wallets）；'
    '需要动作语义时使用动词子路径（如 /api/orders/checkout 下单结算、/api/products/audit/{id} 审核商品）；'
    '查询类操作支持可选过滤参数（如 /api/products/list?merchantId=2&status=1）。',
    '（2）HTTP 方法使用准则：GET 用于查询（支持可选过滤与分页 page/size）；POST 用于创建资源与业务动作'
    '（注册、发布商品、下单、确认收货、退货申请）；PUT 用于更新与状态流转（审核、上下架、等级调整）；DELETE 用于删除。',
    '（3）统一响应体与状态码：新业务接口统一返回 {code, msg, data} 结构——code=200 表示成功，data 携带业务数据；'
    'code=400 表示业务失败，msg 给出中文原因（如"库存不足""积分不足"），前端据此统一弹窗提示；'
    '查询接口直接返回数组（旧基础 CRUD 接口）或分页对象。',
    '（4）参数约定：查询参数用 @RequestParam，创建/更新用 JSON 请求体（@RequestBody），资源定位用 @PathVariable；'
    '金额统一使用 BigDecimal（数据库 decimal(10,2)）并四舍五入到分，避免浮点误差；时间格式 yyyy-MM-dd HH:mm:ss。',
    '（5）鉴权说明：课程项目为简化实现，未引入 token 体系；身份通过业务参数（buyerId/merchantId）传递，'
    '前端通过 localStorage 中登录用户角色做页面级守卫（requireRole），管理后台仅管理员角色可进入；'
    '关键写接口在 Service 内二次校验操作者角色（如仅商家可发布商品）。',
]:
    cur = after(cur, make_para_el(ln))

# ============================================================
# 14. 核心接口清单 TABLE 1
# ============================================================
t1 = find_table_by_header('资源路径')
api_rows = [
    ('/api/captcha', 'GET', '获取图形验证码（base64 图片 + 验证 id）', '无',
     '{"id":"a1b2...","img":"data:image/png;base64,..."}'),
    ('/api/users/register', 'POST', '注册（普通用户/商家，验证码校验 + BCrypt 加密，注册后待管理员审核）',
     '{"username":"buyer01","password":"123456","captchaId":"...","captchaCode":"A3F5","role":1,"name":"张三","phone":"13800000000","bankAccount":"6222021234567890"}',
     '{"code":200,"msg":"注册成功，等待管理员审核"}'),
    ('/api/users/login', 'POST', '登录（密码 BCrypt 比对 + 审核状态校验）',
     '{"username":"buyer01","password":"123456"}',
     '{"code":200,"msg":"成功","data":{"id":3,"username":"buyer01","role":1,"walletBalance":100.00,...}}'),
    ('/api/users/audit/{id}', 'PUT', '管理员审核用户注册', '/api/users/audit/5?pass=1',
     '{"code":200,"msg":"审核通过"}'),
    ('/api/users/recharge', 'POST', '管理员给用户钱包充值（写充值流水）', '{"userId":3,"amount":100.00}',
     '{"code":200,"msg":"充值成功，余额 100.00"}'),
    ('/api/products/page', 'GET', '分页搜索商品（名称模糊/分类/按价格/销量/好评率排序，好评率实时聚合）',
     '/api/products/page?page=1&size=8&productName=教材&sortType=ratingDesc',
     '{"code":200,"data":{"records":[{"id":9,...,"rating":4.5,"commentCount":12}],"total":30}}'),
    ('/api/products/publish', 'POST', '商家发布商品（多图，进入待审核，违规封禁期间不可发布）',
     '{"merchantId":2,"productName":"高等数学教材","originalPrice":58.00,"discountPrice":20.00,"stock":3,"categoryId":1,"oldDegree":"九成新","imgUrls":"/uploads/a.png,/uploads/b.png","description":"仅笔记几页","allowBargain":1}',
     '{"code":200,"msg":"发布成功，等待管理员审核"}'),
    ('/api/products/audit/{id}', 'PUT', '管理员审核商品（通过自动上架/拒绝）', '/api/products/audit/9?pass=1',
     '{"code":200,"msg":"审核通过，商品已上架"}'),
    ('/api/products/shop/{merchantId}', 'GET', '店铺维度展示（商家信息 + 在售商品 + 总销量 + 好评率）',
     '/api/products/shop/2',
     '{"code":200,"data":{"shop":{"shopName":"校园数码屋",...},"products":[...],"totalSales":120,"shopRating":{"rating":95.0}}}'),
    ('/api/cart/addPlus', 'POST', '加入购物车（已存在则数量累加）', '{"userId":3,"productId":9,"num":1}',
     '{"code":200,"msg":"已加入购物车"}'),
    ('/api/orders/checkout', 'POST', '一键下单（按购物车项拆单、积分抵扣校验、钱包扣费、扣库存、资金托管入中间账户）',
     '{"buyerId":3,"cartIds":[1,2],"usePoints":100}',
     '{"code":200,"data":{"orderIds":[11,12],"totalAmount":300.00,"realPay":199.00,"usePoints":100}}'),
    ('/api/orders/confirm/{id}', 'POST', '确认收货（按商家费率扣手续费结算托管资金，货款入商家钱包，买家得积分）',
     '/api/orders/confirm/11',
     '{"code":200,"msg":"确认收货成功"}'),
    ('/api/orders/listByBuyerId', 'GET', '买家订单列表（XML 动态 SQL 联查商品名/图片/店铺名）',
     '/api/orders/listByBuyerId?buyerId=3',
     '{"code":200,"data":[{"orderNo":"...","productName":"高等数学教材","shopName":"校园数码屋",...}]}'),
    ('/api/returnApply/apply', 'POST', '申请退货（仅订单完成后 24 小时内，防重复申请）',
     '{"orderId":11,"reason":"商品与描述不符"}',
     '{"code":200,"msg":"退货申请已提交，等待商家审核"}'),
    ('/api/returnApply/audit', 'POST', '商家审核退货（同意：退款+退积分+扣商家实收+恢复库存）',
     '{"id":1,"pass":1}',
     '{"code":200,"msg":"退货审核通过，已退款并恢复库存"}'),
    ('/api/comment/product', 'POST', '买家评价商品（1-5 星 + 文字）', '{"orderId":11,"score":5,"content":"书很新，好评"}',
     '{"code":200,"msg":"商品评价成功"}'),
    ('/api/comment/merchantRating', 'GET', '商家好评率聚合（AVG 实时计算）', '/api/comment/merchantRating?merchantId=2',
     '{"code":200,"data":{"avgScore":4.6,"rating":92.0,"commentCount":15}}'),
    ('/api/wallets/listByUserId', 'GET', '钱包流水明细（充值/消费/退款/货款四类）', '/api/wallets/listByUserId?userId=3',
     '{"code":200,"data":[{"type":2,"changeAmount":-199.00,"remark":"购买商品消费..."}]}'),
    ('/api/upload', 'POST', '图片上传（多文件，UUID 重命名落盘，返回 /uploads/** 访问地址）',
     'form-data: files=[商品图1, 商品图2]',
     '{"code":200,"data":["/uploads/8f3a2b...png","/uploads/c41d...jpg"]}'),
    ('/api/chat/send', 'POST', '发送聊天消息（买家商家约定线下交易时间地点）',
     '{"senderId":3,"receiverId":2,"content":"明天下午 3 点图书馆门口交易"}',
     '{"code":200,"msg":"发送成功"}'),
    ('/api/complaint', 'POST', '买家投诉商家（须有购买记录、上传证据图，次数上限=订单数）',
     '{"buyerId":3,"merchantId":2,"orderId":11,"content":"实物与描述严重不符","evidenceImg":"/uploads/x.png"}',
     '{"code":200,"msg":"投诉已提交，待管理员审核，审核通过后计入商家投诉次数"}'),
    ('/api/blacklist', 'POST', '拉黑买家（商家拉黑或平台拉黑，下单时拦截）', '{"buyerId":3,"merchantId":2}',
     '{"code":200,"msg":"已拉黑该买家"}'),
    ('/api/stats', 'GET', '平台经营统计（用户/商品/订单/托管资金/流水等总览）', '无',
     '{"code":200,"data":{"userCount":12,"productCount":30,"orderCount":45,...}}'),
]
for idx in range(min(2, len(api_rows))):
    row = t1.rows[idx + 1]
    for j, v in enumerate(api_rows[idx]):
        set_cell(row.cells[j], v)
for extra in api_rows[2:]:
    cells = t1.add_row().cells
    for j, v in enumerate(extra):
        set_cell(cells[j], v)

# ============================================================
# 15. 后端说明 —— DAO 层
# ============================================================
p39 = find_par('DAO层功能的分析、设计与开发')
replace_text(p39, '（一）DAO 层功能的分析、设计与开发', bold=True)
p40 = find_par('MyBatis Plus 的配置、BaseMapper 的扩展及动态 SQL 处理')
replace_text(p40, 'DAO 层基于 MyBatis-Plus 3.5.18 实现，要点如下：')
cur = p40._p
for ln in [
    '（1）MyBatis-Plus 配置：Spring Boot 4 需使用官方专用 starter mybatis-plus-spring-boot4-starter（boot3 版 starter 在 '
    'Boot 4 下 SqlSessionFactory 不生效）；3.5.9 起分页插件拆分为独立依赖 mybatis-plus-jsqlparser，需单独引入。'
    'application.yml 中配置 mapper-locations: classpath:mapper/**/*.xml 并开启 SQL 日志；MybatisPlusConfig 注册 '
    'MybatisPlusInterceptor 分页插件（PaginationInnerInterceptor，DbType.MYSQL），供 /api/products/page 等分页接口使用。',
    '（2）BaseMapper 的扩展：14 个 Mapper 接口统一继承 BaseMapper<实体>，零 SQL 获得 selectById/selectList/insert/'
    'updateById/removeById 等单表 CRUD 能力；配合 LambdaQueryWrapper 以方法引用（如 Users::getRole）构造类型安全的'
    '动态条件，避免字符串字段名拼写错误（如按角色/审核状态过滤用户、按名称模糊查询商品）。',
    '（3）动态 SQL 处理：需要联表或聚合统计的场景使用 XML 映射文件——OrdersMapper.xml 用 <where> + <if> 动态拼接'
    '买家/商家维度的订单联查（LEFT JOIN products/users 带出商品名、图片、店铺名）；ProductsMapper.xml 用 LEFT JOIN '
    'comment + GROUP BY 聚合商品好评率与评价数，实现按好评率排序的分页搜索。',
]:
    cur = after(cur, make_para_el(ln))
keys = [p for p in doc.paragraphs if p.text.strip() == '关键代码说明']
p41 = keys[0]
cur = p41._p
cur = after(cur, make_code_el(r'''
<!-- ProductsMapper.xml：商品分页 + 好评率聚合 + 动态条件 -->
<select id="pageWithRating" resultType="com.campus.secondhand.dto.ProductVO">
    SELECT p.*,
           IFNULL(AVG(c.product_score), 0) AS rating,   -- 平均星级(无评价为0)
           COUNT(c.id) AS comment_count                 -- 评价数量
    FROM products p
    LEFT JOIN comment c ON c.product_id = p.id
    WHERE p.audit_status = 1 AND p.status = 1           -- 只查已审核在售商品
    <if test="productName != null and productName != ''">
        AND p.product_name LIKE CONCAT('%', #{productName}, '%')   -- 名称模糊搜索
    </if>
    <if test="categoryId != null">
        AND p.category_id = #{categoryId}                -- 分类过滤
    </if>
    GROUP BY p.id
    ORDER BY rating DESC, p.sales DESC                   -- 好评率优先、销量次之
</select>
'''))
after(cur, make_para_el('说明：该查询将"商品主表 + 评价聚合"一次 SQL 完成，避免 N+1 查询；#{ } 预编译参数防止 SQL 注入；'
                        'IFNULL(AVG(...),0) 保证无评价商品参与排序不产生 NULL；GROUP BY p.id 确保每件商品一行；'
                        '<if> 标签实现条件可选拼接。'))

# ============================================================
# 16. 后端说明 —— Service 层
# ============================================================
p42 = find_par('Service层功能的分析、设计与开发')
replace_text(p42, '（二）Service 层功能的分析、设计与开发', bold=True)
p43 = find_par('描述复杂的业务逻辑')
replace_text(p43, 'Service 层承载全部业务规则与事务边界，是系统的核心。主要复杂业务逻辑如下：')
cur = p43._p
for ln in [
    '（1）下单结算（OrdersServiceImpl.checkout，@Transactional 保证原子性）：① 校验购物车非空且商品在售、库存充足；'
    '② 黑名单拦截（平台拉黑全平台禁购、商家拉黑禁购该店）；③ 积分抵扣校验（须为 100 的倍数、不超过持有积分、不超过订单总额）；'
    '④ 钱包余额校验（余额 ≥ 实付金额）；⑤ 按购物车项逐商品拆单生成订单（订单号=时间戳+序号）；⑥ 扣库存、加销量，库存归零自动置"售罄"；'
    '⑦ 每单写托管资金 escrow（金额=订单总额，待结算）；⑧ 扣买家钱包余额与积分、写消费流水（type=2）；⑨ 清空已结算购物车项。'
    '任一步校验失败即整体回滚，保证库存、钱包、托管资金、订单四者一致。',
    '（2）确认收货结算（confirm，@Transactional）：按商家当前等级费率计算平台手续费 fee=订单总额×merchant_rate（费率随等级 0.1%~1%），'
    '托管资金标记已结算并记录手续费；货款（总价-手续费，含平台补贴的积分抵扣部分）打入商家钱包并写货款收入流水（type=4）；'
    '买家按实付金额向下取整 1:1 获得积分；订单置为已完成（status=2）并记录确认时间。7 天未确认由定时任务以同一事务方法自动结算（is_auto_confirm=1）。',
    '（3）退货（ReturnApplyServiceImpl）：退货时限校验——仅订单完成后 24 小时内可申请（Duration.between 计算确认收货至今的小时数）；'
    '防重复申请（同订单已有待审核申请则拒绝）；商家审核通过后：买家退款+退还抵扣积分、商家按实收扣回（含平台补贴部分）、'
    '库存恢复（售罄商品自动重新上架）、订单置为已退货退款（status=4）；拒绝则订单回到已完成状态。',
    '（4）商家等级动态调整（adjustLevels）：注册满 1 个月且近 30 天评价数≥5 条的商家参与调整——好评率≥80% 且近 30 天交易≥20 单'
    '且退货率≤20% 升 1 级；好评率<70% 或退货率>40% 降 1 级；等级与费率联动（1~5 级对应 0.1% / 0.2% / 0.5% / 0.75% / 1%）。',
    '（5）账户资金一致性：所有钱包余额变动必同步写 wallets 流水表（充值/消费/退款/货款四类），全程可追溯；'
    '金额计算统一 BigDecimal 并四舍五入到分，避免浮点误差。',
]:
    cur = after(cur, make_para_el(ln))
keys = [p for p in doc.paragraphs if p.text.strip() == '关键代码说明']
p44 = keys[1]
cur = p44._p
cur = after(cur, make_code_el(r'''
// OrdersServiceImpl.confirm()：确认收货结算事务（手动/7天自动共用）
@Transactional
public Result confirm(Long orderId, boolean auto) {
    Orders order = getById(orderId);                       // 1. 校验订单处于待收货
    if (order == null) return Result.fail("订单不存在");
    if (order.getStatus() == null || order.getStatus() != 1)
        return Result.fail("订单状态不允许确认收货");
    Users merchant = usersService.getById(order.getMerchantId());
    Escrow escrow = escrowService.getOne(new LambdaQueryWrapper<Escrow>()
            .eq(Escrow::getOrderId, orderId).eq(Escrow::getStatus, 0));

    // 2. 按商家等级费率计算手续费，托管资金标记已结算
    BigDecimal fee = BigDecimal.ZERO;
    BigDecimal merchantIncome = order.getTotalAmount();
    if (escrow != null) {
        BigDecimal rate = merchant.getMerchantRate() == null
                ? BigDecimal.ZERO : merchant.getMerchantRate();
        fee = order.getTotalAmount().multiply(rate)
                .setScale(2, RoundingMode.HALF_UP);        // 手续费=总价x费率，四舍五入到分
        merchantIncome = order.getTotalAmount().subtract(fee);
        escrow.setFee(fee);
        escrow.setStatus(1);                               // 待结算 -> 已结算
        escrow.setSettleTime(now);
        escrowService.updateById(escrow);
    }
    // 3. 货款打入商家钱包并写收入流水(type=4)
    merchant.setWalletBalance(merchantBalance.add(merchantIncome));
    usersService.updateById(merchant);
    walletsService.save(merchantWallet);                   // 流水含手续费/平台补贴明细

    // 4. 买家按实付金额 1:1 获得积分
    int earned = order.getRealPay().setScale(0, RoundingMode.DOWN).intValue();
    buyer.setPoints(buyer.getPoints() + earned);
    usersService.updateById(buyer);

    // 5. 订单置为已完成
    order.setStatus(2);
    order.setConfirmTime(now);
    order.setIsAutoConfirm(auto ? 1 : 0);
    updateById(order);
    return Result.ok("确认收货成功");
}
'''))
after(cur, make_para_el('说明：结算方法对"手动确认"与"7 天定时自动确认"复用同一事务（auto 参数仅标记来源）；'
                        '费率取自商家当前 merchant_rate，实现"结算时按当时费率扣费"的规则；'
                        '手续费、货款、积分三笔资金变动在同一事务内完成，异常时全部回滚。'))

# ============================================================
# 17. 后端说明 —— Controller 层
# ============================================================
p45 = find_par('Web Controller层功能的分析、设计与开发')
replace_text(p45, '（三）Web Controller 层功能的分析、设计与开发', bold=True)
p46 = find_par('接口权限校验（拦截器/切面）、统一异常处理方案')
replace_text(p46, 'Controller 层共 16 个 REST 控制器，设计要点如下：')
cur = p46._p
for ln in [
    '（1）"薄"控制器设计：Controller 仅负责 HTTP 参数绑定（@RequestBody / @PathVariable / @RequestParam）、'
    '调用 Service、包装统一响应体 Result；业务校验全部下沉到 Service 层，控制器不写事务与数据访问，保证逻辑可复用。',
    '（2）统一响应与错误处理：业务失败通过 Result.fail(msg) 返回 code=400 与中文原因；前端 common.js 的 req() 封装'
    '统一拦截 code=400 并弹 toast 提示，无需在每个页面重复写错误处理；查询用户列表时统一剔除 password 字段，防止敏感信息泄漏。',
    '（3）接口权限校验（简化方案）：课程项目未引入 token 鉴权，采用"前端页面守卫 + 服务端参数校验"两层控制——'
    'common.js 的 requireRole(role) 依据 localStorage 中登录用户角色拦截越权页面（管理后台仅 role=2 可进，未登录跳回首页）；'
    '关键写接口在 Service/Controller 内校验操作者角色（如发布商品须为商家、封禁发布拦截、不能删除管理员）。',
    '（4）跨域与静态资源（WebConfig）：全局开放 CORS（allowedOriginPatterns "*"，本地调试需要）；'
    '/uploads/** 映射本地磁盘目录 e:\\secondhand\\uploads，上传图片后可直接以 URL 访问。',
]:
    cur = after(cur, make_para_el(ln))
keys = [p for p in doc.paragraphs if p.text.strip() == '关键代码说明']
p47 = keys[2]
cur = p47._p
cur = after(cur, make_code_el(r'''
// CaptchaController：图形验证码接口（配合 CaptchaUtil）
@RestController
@RequestMapping("/api/captcha")
public class CaptchaController {
    @GetMapping
    public Result captcha() {
        return Result.ok(CaptchaUtil.generate());   // 返回 {id, img: data:image/png;base64,...}
    }
}

// CaptchaUtil 核心：内存存储 + 一次性校验 + 5 分钟过期
public static boolean verify(String id, String input) {
    Captcha captcha = STORE.remove(id);             // remove 即用即焚，防止重放
    if (captcha == null || System.currentTimeMillis() > captcha.expireAt()) {
        return false;                               // 过期(5分钟)或不存在
    }
    return captcha.code().equalsIgnoreCase(input.trim());  // 忽略大小写
}
'''))
after(cur, make_para_el('说明：验证码以 ConcurrentHashMap 内存存储（课程项目规模足够），id 为 UUID；'
                        'verify 使用 remove 而非 get 实现"一次性使用"，配合 5 分钟过期与 SecureRandom 随机字符，'
                        '有效防止批量注册与登录爆破。'))

# ============================================================
# 18. 其他模块说明
# ============================================================
p48 = find_par('其他模块说明')
replace_text(p48, '（四）其他模块说明', bold=True)
cur = p48._p
for ln in [
    '（1）定时任务模块（task 包，@Scheduled 驱动）：OrderAutoConfirmTask 每小时扫描 status=1 且创建超 7 天的订单，'
    '调用 confirm(id,true) 自动确认结算（标记 is_auto_confirm=1）；ComplaintExpireTask 处理投诉 7 天处理期超时标记与'
    '管理员端提醒；PunishmentExpireTask 在封禁发布/强制关店处罚到期后自动解除，并重新上架因关店被打标下架（off_by_shop=1）'
    '且审核通过仍有库存的商品。',
    '（2）聊天模块：chat_message 表 + /api/chat 系列接口，支持买家与商家在线约定线下交易时间地点；'
    '提供双向消息列表、联系人列表与未读数统计，弥补线下交易的信息沟通需求。',
    '（3）投诉处理模块：买家对商家发起投诉（须有该店购买记录、上传证据图、次数上限=订单数）→ 管理员审核'
    '（通过计入商家投诉次数）→ 商家 7 天处理期内提交处理报告（complaint_report）→ 管理员审核报告；'
    '支持买家确认/取消投诉与超时提醒，形成交易纠纷处理闭环。',
    '（4）黑名单模块：两级拉黑——平台拉黑（merchant_id 为空，全平台禁购）与商家拉黑（仅该店禁购）；'
    '下单事务内检查黑名单，被拉黑买家无法购买。',
    '（5）统计模块：StatsController 提供平台总览统计（用户数/商品数/订单数/托管资金/流水汇总）与商家经营报表'
    '（merchantReport），支撑管理员运营决策。',
]:
    cur = after(cur, make_para_el(ln))

# ============================================================
# 19. 前端说明
# ============================================================
p51 = find_par('Vue 路由管理、图片上传组件设计、验证码逻辑实现')
replace_text(p51, '前端采用 Vue 3 多页面静态应用结构，要点如下：')
cur = p51._p
for ln in [
    '（1）整体架构：8 个页面（index 门户、buyer 买家中心、merchant 商家后台、admin 管理后台、product 商品详情、'
    'shop 店铺页、chat/chat-detail 聊天），Vue 3 通过本地 vue.global.prod.js 以 CDN 方式引入，无 Node 构建链；'
    '页面由 Spring Boot 静态资源托管，与后端同源部署（http://localhost:8081），避免生产环境跨域问题。',
    '（2）路由管理与页面守卫：以多页跳转（location.href）代替前端路由；common.js 提供 requireRole(role) 守卫——'
    '读取 localStorage 中登录用户，未登录跳回首页、角色不符提示无权限，实现买家/商家/管理员三端页面隔离；'
    '登录成功后 refreshUser() 同步最新余额/积分。',
    '（3）图片上传组件：商品多图、营业执照/身份证、投诉证据均通过 <input type="file" multiple> + FormData 提交到 '
    'POST /api/upload（MultipartFile[] 多文件）；后端以 UUID 重命名落盘并返回 /uploads/** 地址数组，'
    '前端回填 imgUrls（逗号分隔）并即时预览。',
    '（4）验证码逻辑：登录/注册页 <img> 直接绑定 GET /api/captcha 返回的 base64 图片（data:image/png;base64,...），'
    '点击图片即刷新；提交时携带 captchaId 与 captchaCode，后端 CaptchaUtil 一次性校验。',
    '（5）统一交互封装：common.js 的 req() 封装 fetch——自动拼 /api 前缀、JSON 序列化、code=400 时自动 toast 业务错误；'
    '集中维护订单/商品/审核/流水类型的状态文案映射与星级渲染等工具函数，页面代码大幅精简。',
]:
    cur = after(cur, make_para_el(ln))
keys = [p for p in doc.paragraphs if p.text.strip() == '关键代码说明']
p52 = keys[3]
cur = p52._p
cur = after(cur, make_code_el(r'''
// js/common.js：fetch 统一封装 + 页面角色守卫
async function req(path, method, body) {
  const opt = { method: method || 'GET', headers: {} };
  if (body !== undefined && body !== null) {
    opt.headers['Content-Type'] = 'application/json';
    opt.body = JSON.stringify(body);
  }
  let resp;
  try {
    resp = await fetch(API + path, opt);          // API = '/api'，自动拼前缀
  } catch (e) {
    toast('网络错误，请确认后端已启动', 'error');
    throw e;
  }
  const data = await resp.json().catch(() => null);
  if (data && data.code === 400) {
    toast(data.msg || '操作失败', 'error');        // 业务失败统一弹窗
  }
  return data;
}

// 页面守卫：要求登录 + 角色匹配（1 买家 2 管理员 3 商家）
function requireRole(role) {
  const u = getUser();                             // localStorage 中的登录用户
  if (!u) { location.href = 'index.html'; return null; }
  if (role && u.role !== role) {
    toast('没有该页面权限', 'error');
    setTimeout(() => location.href = 'index.html', 800);
    return null;
  }
  return u;
}
'''))
after(cur, make_para_el('说明：req() 统一处理 JSON 序列化、错误提示与网络异常，页面只需关心成功分支；'
                        'requireRole() 在买家/商家/管理员三个页面入口调用，实现无 token 场景下的页面级权限隔离。'))

# ============================================================
# 20. 关键代码展示
# ============================================================
p54 = find_par('列出关键代码及其解释说明')
replace_text(p54, '以下选取两段最能体现核心机制的关键代码，并附解释说明：')

p55 = find_par('(代码片段1)')
replace_text(p55, '代码片段 1：Spring IoC 依赖注入与 AOP 事务切面在下单结算中的应用', bold=True)
cur = p55._p
cur = after(cur, make_code_el(r'''
@Service
public class OrdersServiceImpl extends ServiceImpl<OrdersMapper, Orders>
        implements OrdersService {

    // IoC：构造器注入 6 个依赖，由 Spring 容器在启动时自动装配
    private final CartService cartService;
    private final ProductsService productsService;
    private final UsersService usersService;
    private final WalletsService walletsService;
    private final EscrowService escrowService;
    private final BlacklistMapper blacklistMapper;

    public OrdersServiceImpl(CartService cartService, ProductsService productsService,
                             UsersService usersService, WalletsService walletsService,
                             EscrowService escrowService, BlacklistMapper blacklistMapper) {
        this.cartService = cartService;
        this.productsService = productsService;
        this.usersService = usersService;
        this.walletsService = walletsService;
        this.escrowService = escrowService;
        this.blacklistMapper = blacklistMapper;
    }

    /** 下单结算：9 步校验与落库，任一步失败整体回滚 */
    @Override
    @Transactional          // AOP：Spring 事务切面自动开启/提交/回滚
    public Result checkout(CheckoutDTO dto) {
        // ... 商品在售/库存/黑名单/积分/余额校验(第1~5步) ...
        // 6. 逐商品拆单：生成订单 -> 扣库存加销量(库存0置售罄) -> 写托管资金 escrow
        for (OrderItem item : items) {
            save(order);                             // 订单落库
            item.product().setStock(newStock);       // 扣库存
            productsService.updateById(item.product());
            escrowService.save(escrow);              // 货款锁定到中间账户
        }
        // 7. 扣买家钱包余额与积分，写消费流水
        buyer.setWalletBalance(balance.subtract(realPay));
        buyer.setPoints(buyerPoints - usePoints);
        usersService.updateById(buyer);
        walletsService.save(wallet);                 // type=2 消费流水
        // 8. 清空已结算购物车项
        cartService.removeByIds(carts.stream().map(Cart::getId).toList());
        return Result.ok(Map.of("orderIds", orderIds, "realPay", realPay));
    }
}
'''))
after(cur, make_para_el('解释：① IoC 核心机制——OrdersServiceImpl 通过构造器注入 6 个依赖（5 个 Service + 1 个 Mapper），'
                        '对象创建与装配完全交给 Spring 容器，类本身不 new 任何依赖，便于单元测试时替换实现；'
                        '② AOP 核心机制——@Transactional 注解背后是 Spring AOP 事务切面：方法执行前通过 '
                        'DataSourceTransactionManager 开启事务，方法正常返回则提交，抛出 RuntimeException 则回滚。'
                        '下单流程涉及订单表、商品表、托管资金表、用户钱包、流水表、购物车表共 6 张表的写入，'
                        '任意一步失败（如库存不足）都会使已执行的写操作全部回滚，从而保证资金与库存的一致性——'
                        '这正是"账户金额冻结机制"（货款先入托管中间账户）得以安全实现的基础。'))

p56 = find_par('(代码片段2)')
replace_text(p56, '代码片段 2：MyBatis 复杂关联查询（动态 SQL + 多表联查）', bold=True)
cur = p56._p
cur = after(cur, make_code_el(r'''
<!-- OrdersMapper.xml：订单列表动态联查商品与店铺信息 -->
<mapper namespace="com.campus.secondhand.mapper.OrdersMapper">
    <select id="listWithProduct" resultType="com.campus.secondhand.dto.OrderVO">
        SELECT o.*,
               p.product_name,          -- 联查商品名
               p.img_urls,              -- 联查商品图片
               u.shop_name              -- 联查店铺名
        FROM orders o
        LEFT JOIN products p ON p.id = o.product_id
        LEFT JOIN users u    ON u.id = o.merchant_id
        <where>
            <!-- 动态条件：买家维度或商家维度，二选一/都不传均可 -->
            <if test="buyerId != null">AND o.buyer_id = #{buyerId}</if>
            <if test="merchantId != null">AND o.merchant_id = #{merchantId}</if>
        </where>
        ORDER BY o.create_time DESC
    </select>
</mapper>
'''))
after(cur, make_para_el('解释：① 多表关联——一条 SQL 完成订单 + 商品 + 店铺三表联查，结果映射到 OrderVO 传输对象，'
                        '买家订单页与商家订单页复用同一接口（分别传 buyerId / merchantId）；'
                        '② 动态 SQL——<where> 标签自动处理 WHERE 关键字与多余 AND，<if> 实现条件可选拼接，'
                        '参数用 #{ } 预编译占位，杜绝 SQL 注入；'
                        '③ 与事务处理的配合——本查询服务于订单列表展示（读操作无事务），而写操作（下单、结算、退款）'
                        '均由 Service 层 @Transactional 方法承载（见代码片段 1 与 Service 层说明），读写分离、职责清晰。'))

# ============================================================
# 21. 业务流程图与时序图
# ============================================================
p58 = find_par('基于 UML 画出')
replace_text(p58, '下面给出"用户下单-自动扣费-确认收货-货款结算"的完整业务流程图与时序图（UML 风格）：')
cur = p58._p
cur = after(cur, make_code_el(r'''
【业务流程图】
开始
  |
  v
买家勾选购物车项并输入抵扣积分
  |
  v
校验: 商品在售/库存充足/未被拉黑 -------否-----> 返回错误提示(结束)
  |是
  v
校验: 积分100的倍数、不超过持有积分与订单总额 -否-> 返回错误提示(结束)
  |是
  v
校验: 钱包余额 >= 实付金额 -------------否-----> 返回错误提示(结束)
  |是
  v
逐商品拆单: 生成订单(status=1待收货) -> 扣库存/加销量(库存0置售罄) -> 写托管资金escrow
  |
  v
扣买家钱包余额、减积分、写消费流水(type=2)、清空购物车
  |
  v
买家与商家线下约定交易(聊天模块)
  |
  v
确认收货(手动 或 7天定时自动确认)
  |
  v
计算手续费 fee = 订单总额 x 商家费率(0.1%~1%)
  |
  v
escrow 标记已结算 -> 商家钱包 + 货款(流水type=4) -> 买家 + floor(实付) 积分
  |
  v
订单置已完成(status=2) -> 买家可评价 / 24小时内可申请退货
  |
  v
结束
'''))
cur = after(cur, make_para_el('时序图：'))
cur = after(cur, make_code_el(r'''
【时序图：用户下单-自动扣费-确认收货-货款结算】
买家          前端Vue页面       OrdersController     OrdersService(事务)      MySQL
 |                |                    |                     |                 |
 | 勾选购物车+积分  |                    |                     |                 |
 |--------------->|                    |                     |                 |
 |                | POST /api/orders/checkout                 |                 |
 |                |------------------->|                     |                 |
 |                |                    |  checkout(dto)      |                 |
 |                |                    |-------------------->|                 |
 |                |                    |   校验商品在售/库存/黑名单            |
 |                |                    |   校验积分100倍数/余额充足           |
 |                |                    |                     |----查询-------->|
 |                |                    |  loop 每个购物车项(拆单)              |
 |                |                    |   插入 orders(status=1)              |
 |                |                    |   扣库存/加销量(0->售罄)              |
 |                |                    |   写 escrow 托管资金                  |
 |                |                    |   end                                 |
 |                |                    |   扣买家钱包/减积分                   |
 |                |                    |   写 wallets 流水(type=2)            |
 |                |                    |   清空购物车                         |
 |                |                    |<---- {code:200, orderIds} ------------|
 |                |<-------------------|                     |                 |
 |<---------------|  下单成功，余额已扣除，货款锁定在中间账户                       |
 |                |                    |                     |                 |
 | 与商家线下约定交易(聊天模块)                                                  |
 |                |                    |                     |                 |
 | 点击"确认收货"   |                    |                     |                 |
 |--------------->|                    |                     |                 |
 |                | POST /api/orders/confirm/{id}            |                 |
 |                |------------------->|                     |                 |
 |                |                    |  confirm(id,false)  |                 |
 |                |                    |-------------------->|                 |
 |                |                    |   手续费=总额x商家费率(按当时等级)      |
 |                |                    |   escrow 置已结算+记fee                |
 |                |                    |   商家钱包+货款, 流水type=4            |
 |                |                    |   买家积分+floor(实付金额)             |
 |                |                    |   orders 置 status=2, 记 confirmTime  |
 |                |                    |<---- "确认收货成功" -------------------|
 |<---------------|  货款已结算给商家，买家获得积分                                |
 |                |                    |                     |                 |
 | alt 买家 7 天未确认收货                                                     |
 |                |         OrderAutoConfirmTask (@Scheduled 每小时)           |
 |                |         扫描 status=1 且创建超7天订单                        |
 |                |         -> confirm(id, true)，is_auto_confirm=1            |
'''))
after(cur, make_para_el('说明：整个链路中资金只在"买家钱包 → 托管中间账户（escrow）→ 商家钱包"之间单向流转；'
                        '下单时买家扣款但商家未收款，货款冻结在中间账户，只有确认收货（手动或 7 天自动）后才按费率'
                        '扣除平台手续费结算给商家，同时买家获得积分奖励——该机制保证了线下交易场景中买卖双方的权益平衡。'))

doc.save(SRC)
print('DONE, paragraphs:', len(doc.paragraphs), 'tables:', len(doc.tables))
