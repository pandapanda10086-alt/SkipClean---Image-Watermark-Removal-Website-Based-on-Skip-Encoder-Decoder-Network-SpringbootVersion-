package com.minx.skipclean.mapper;

import com.minx.skipclean.entity.WatermarkRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 图片处理记录的Mapper接口
 */
@Mapper
public interface WatermarkRecordMapper {

    /**
     * 新增处理记录（提交图片处理请求时）
     * @param record 处理记录实体
     * @return 影响行数
     */
    int insert(WatermarkRecord record);

    /**
     * 根据ID更新处理记录状态（处理中/成功/失败）
     * @param record 包含id、processStatus、resultFilename等信息
     * @return 影响行数
     */
    int updateStatusById(WatermarkRecord record);

    /**
     * 根据ID查询处理记录（获取结果图路径等）
     * @param id 记录ID
     * @return 处理记录实体
     */
    WatermarkRecord selectById(Long id);
}