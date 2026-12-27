package cn.edu.sdupsl.labor.mapper;

import cn.edu.sdupsl.labor.entity.ActInternalEvent;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ActInternalEventMapper extends BaseMapper<ActInternalEvent> {

    @Update("UPDATE act_internal_event SET current_count = current_count + 1 WHERE id = #{id} AND (max_quota = 0 OR current_count < max_quota)")
    int incrementQuotaAtomic(@Param("id") Long id);

    @Update("UPDATE act_internal_event SET current_count = current_count - 1 WHERE id = #{id} AND current_count > 0")
    int decrementQuotaAtomic(@Param("id") Long id);
}
