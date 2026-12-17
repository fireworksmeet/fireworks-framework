package com.yzm.fireworks.mybatisplus.model;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 带人员审计的实体基类（适合 B 端管理表）。
 *
 * <p><b>框架不提供自动填充</b>：{@code createdBy} / {@code updatedBy} 由业务在写库代码中显式赋值
 * （如从当前登录上下文取操作人 ID，无登录上下文的定时任务 / MQ 消费由业务决定留空或写系统标识）。
 * <p>字段上仍保留 {@code @TableField(fill = ...)} 标记，便于业务将来自行声明 {@code MetaObjectHandler}
 * 时直接复用；框架未注册 handler 时不会生效。
 *
 * <p><b>这里只存用户 id，不存姓名</b>：姓名会变（改名、离职），存快照会让同一列新旧混杂。
 * 展示时按 id 批量补全；只有订单、合同这类凭证表才需要姓名快照，那时由业务自己加列。
 *
 * @author JYuan
 * @see BaseEntity 时间字段同样需要显式赋值
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public abstract class BaseOperatorEntity extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 创建人：插入时显式赋值（或由业务自定义 MetaObjectHandler 填充）
     */
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private Long createdBy;

    /**
     * 更新人：插入与更新时显式赋值（或由业务自定义 MetaObjectHandler 填充）
     */
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private Long updatedBy;
}
