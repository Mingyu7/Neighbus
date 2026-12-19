package com.neighbus.www;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.neighbus.recruitment.RecruitmentDTO;
import com.neighbus.recruitment.RecruitmentMapper;
import com.neighbus.recruitment.RecruitmentService;

@SpringBootTest
@Transactional // 테스트 데이터는 끝나면 롤백
class RecruitmentJoinClosedTests {

	@Autowired
	RecruitmentService recruitmentService;
	@Autowired
	RecruitmentMapper recruitmentMapper;
	@Autowired
	JdbcTemplate jdbc;

	private int join(String status) {
		Map<String, Object> club = jdbc.queryForMap("SELECT id, write_id FROM clubs LIMIT 1");
		RecruitmentDTO dto = new RecruitmentDTO();
		dto.setClubId((Integer) club.get("id"));
		dto.setWriter((Integer) club.get("write_id"));
		dto.setTitle("closed_test");
		dto.setContent("test");
		dto.setAddress("test");
		dto.setMaxUser(5);
		dto.setMeetingDate("2099-01-01 12:00:00");
		recruitmentMapper.createRecruitment(dto);
		jdbc.update("UPDATE recruitments SET status = ? WHERE id = ?", status, dto.getId());

		Map<String, Object> params = new HashMap<>();
		params.put("recruitmentId", dto.getId());
		params.put("userId", dto.getWriter());
		int result = recruitmentService.joinRecruitment(params);
		assertEquals(result, recruitmentMapper.countMembersByRecruitmentId(dto.getId()));
		return result;
	}

	@Test
	void 마감된_모임에는_참여할_수_없다() {
		assertEquals(0, join("CLOSED"));
	}

	@Test
	void 모집중인_모임에는_참여할_수_있다() {
		assertEquals(1, join("OPEN"));
	}
}
