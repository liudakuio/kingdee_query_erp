package com.ruoyi.kingdee.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 采购收货通知单实体。
 * 字段顺序与提供的表结构保持一致；int8 统一用 Object 承接，numeric 用 BigDecimal，时间统一用字符串。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReceiveNotice {

    /** id（主键） */
    @TableId(value = "fid", type = IdType.INPUT)
    private Object fid;
    /** 联系地址 */
    private String faddress;
    /** 交货地点,枚举: 0 :港口  1 :USP */
    private String fk_usp_combofield;
    /** 供应商联系人 bd_supplierlinkman */
    private Object fproviderlinkmanid;
    /** 业务单元 bos_org */
    private Object forgid;
    /** 金额 */
    private BigDecimal ftotalamount;
    /** 数据来源 */
    private String fk_usp_source;
    /** 关闭时间 */
    private String fclosedate;
    /** 作废状态,枚举: A :未作废  B :已作废 */
    private String fcancelstatus;
    /** 结算路径 ism_settlerelations */
    private Object ftransactepathid;
    /** 修改时间 */
    private String fmodifytime;
    /** 汇率 */
    private BigDecimal fexchangerate;
    /** 含税 */
    private String fistax;
    /** fk_usp_sumnum */
    private Object fk_usp_sumnum;
    /** 异步状态,枚举: A :处理中  B :已完成 */
    private String fasyncstatus;
    /** 供应商 bd_supplier */
    private Object finvoicesupplierid;
    /** 汇率表 bd_exratetable */
    private Object fexratetableid;
    /** 人员 bos_user */
    private Object fcloserid;
    /** 单据编号 */
    private String fbillno;
    /** 版本号 */
    private String fversion;
    /** 业务单元 bos_org */
    private Object fdeptid;
    /** 运输方式,枚举: 0 :海运  1 :陆运  3 :空运 */
    private String fk_usp_radiooptgroupfield;
    /** 单据状态,枚举: A :暂存  B :已提交  C :已审核 */
    private String fbillstatus;
    /** 付款条件 bd_paycondition */
    private Object fpayconditionid;
    /** 审核时间 */
    private String fauditdate;
    /** 单据生成类型,枚举: 0 :手工生成  1 :导入生成  2 :BOTP生成  3 :API生成 */
    private String fbillcretype;
    /** 供应商 bd_supplier */
    private Object fsupplierid;
    /** 供应商 bd_supplier */
    private Object freceivesupplierid;
    /** 业务组 bd_operatorgroup */
    private Object freceivegroupid;
    /** 发票业务类别 bd_invoicebiztype */
    private Object finvoicebiztypeid;
    /** 作废时间 */
    private String fcanceldate;
    /** 人员 bos_user */
    private Object fchangerid;
    /** 换算方式,枚举: 0 :直接汇率  1 :间接汇率 */
    private String fexchangetype;
    /** 供应商联系人 bd_supplierlinkman */
    private Object flinkmanid;
    /** 业务员 bd_operator */
    private Object freceiveclerkid;
    /** 币种 bd_currency */
    private Object fsettlecurrencyid;
    /** 税额 */
    private BigDecimal ftotaltaxamount;
    /** 预提税承担,枚举: 0 :对方承担  1 :我方承担 */
    private String fk_usp_taxbearer;
    /** 人员 bos_user */
    private Object fauditorid;
    /** 单据类型 bos_billtype */
    private Object fbilltypeid;
    /** 业务员 bd_operator */
    private Object foperatorid;
    /** 通知日期 */
    private String fbiztime;
    /** 业务单元 bos_org */
    private Object freceivedeptid;
    /** 变更状态,枚举: A :正常  B :变更中  C :已变更 */
    private String fchangestatus;
    /** 供货联系地址 */
    private String fprovideraddress;
    /** 人员 bos_user */
    private Object fcancelerid;
    /** fk_usp_tracednum */
    private Object fk_usp_tracednum;
    /** 人员 bos_user */
    private Object fcreatorid;
    /** 是否虚单 */
    private String fisvirtualbill;
    /** 变更时间 */
    private String fchangedate;
    /** 业务类型 bd_biztype */
    private Object fbiztypeid;
    /** 计量单位来源,枚举: MAINBILLUNIT :核心单据计量单位  BIZUNIT :默认业务单位 */
    private String funitsrctype;
    /** 人员 bos_user */
    private Object fmodifierid;
    /** 预提税金额 */
    private BigDecimal fk_usp_amountfield;
    /** 交货港口 */
    private String fk_usp_textfield2;
    /** 备注 */
    private String fcomment;
    /** 业务组 bd_operatorgroup */
    private Object foperatorgroupid;
    /** 创建时间 */
    private String fcreatetime;
    /** 运输工具编号 */
    private String fk_usp_textfield1;
    /** 修改人 */
    private Object flastupdateuserid;
    /** 供应商 bd_supplier */
    private Object fprovidersupplierid;
    /** 修改时间 */
    private String flastupdatetime;
    /** 关闭状态,枚举: A :正常  B :已关闭 */
    private String fclosestatus;
    /** 结算方式 bd_settlementtype */
    private Object fsettletypeid;
    /** 付款方式,枚举: CASH :现购  CREDIT :赊购 */
    private String fpaymode;
    /** 业务单元 bos_org */
    private Object freceiveorgid;
    /** 是否预提税 */
    private String fk_usp_withholdingtax;
    /** 汇率日期 */
    private String fexratedate;
    /** 币种 bd_currency */
    private Object fcurrencyid;
    /** 价税合计 */
    private BigDecimal ftotalallamount;
}
