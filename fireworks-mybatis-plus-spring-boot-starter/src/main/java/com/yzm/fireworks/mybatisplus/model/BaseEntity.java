package com.yzm.fireworks.mybatisplus.model;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;

/**
 * 实体基类：主键 + 创建/更新时间。
 *
 * <p><b>框架不提供自动填充</b>：不注册 {@code MetaObjectHandler}，{@code createdAt} / {@code updatedAt}
 * 由业务在写库代码中显式赋值。原因：自动填充只覆盖经过实体的 insert / updateById，
 * 条件构造器更新、手写 SQL、批量等路径仍要手动维护，两套方式混用反而容易漏写。
 * <p>字段上仍保留 {@code @TableField(fill = ...)} 标记：它只是 MyBatis-Plus 的元数据，方便业务
 * 将来自行声明 {@code MetaObjectHandler} 时直接复用；框架未注册 handler 时不会生效，不能据此认为已填充。
 *
 * <p><b>时间类型统一用 {@link Instant}（绝对时间点）</b>；由应用层写入，与数据库时区无关。
 *
 * <p><b>不要给流水 / 日志这类只插入不更新的表继承本类</b>：{@code updatedAt} 会永远等于
 * {@code createdAt}。自己声明 {@code id} + {@code createdAt} 即可。
 *
 * <p><b>主键固定为数据库自增</b>（{@link IdType#AUTO}），会覆盖全局的 {@code id-type} 配置；
 * 需要用 CosId / 雪花发号时，不要继承本类，或在实体上重新声明 {@code id} 字段。
 *
 * @author JYuan
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public abstract class BaseEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键（数据库自增）
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 创建时间：插入时显式赋值（或由业务自定义 MetaObjectHandler 填充）
     */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private Instant createdAt;

    /**
     * 更新时间：插入与更新时显式赋值（或由业务自定义 MetaObjectHandler 填充）
     */
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private Instant updatedAt;
}
