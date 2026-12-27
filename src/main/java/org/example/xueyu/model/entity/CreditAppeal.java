package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("credit_appeal")
public class CreditAppeal {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long creditRecordId;

    private String personId;

    private String appealReason;

    private String status;

    private String reviewerPersonId;

    private String reviewRemark;

    private Long restoreCreditRecordId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    private LocalDateTime reviewTime;
}
