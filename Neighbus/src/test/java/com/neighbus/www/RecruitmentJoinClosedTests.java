package com.neighbus.www;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.neighbus.account.AccountDTO;
import com.neighbus.recruitment.RecruitmentDTO;
import com.neighbus.recruitment.RecruitmentMapper;
import com.neighbus.recruitment.RecruitmentService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional // 테스트 데이터는 끝나면 롤백
class RecruitmentJoinClosedTests {

	@Autowired
	RecruitmentService recruitmentService;
	@Autowired
	RecruitmentMapper recruitmentMapper;
	@Autowired
	JdbcTemplate jdbc;
	@Autowired
	MockMvc mockMvc;

	private RecruitmentDTO create(String status) {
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
		return dto;
	}

	private int join(String status) {
		RecruitmentDTO dto = create(status);
		Map<String, Object> params = new HashMap<>();
		params.put("recruitmentId", dto.getId());
		params.put("userId", dto.getWriter());
		int result = recruitmentService.joinRecruitment(params);
		assertEquals(result, recruitmentMapper.countMembersByRecruitmentId(dto.getId()));
		return result;
	}

	private void expectPage(String status, boolean canJoin) throws Exception {
		AccountDTO viewer = new AccountDTO();
		viewer.setGrade(1);
		var auth = new UsernamePasswordAuthenticationToken(viewer, null, viewer.getAuthorities());
		var response = mockMvc.perform(get("/recruitment/" + create(status).getId())
				.sessionAttr("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(auth))).andReturn().getResponse();
		String html = response.getContentAsString();
		assertEquals(200, response.getStatus());
		assertEquals(canJoin, html.contains("onclick=\"joinRecruitment()\""));
		assertEquals(!canJoin, html.contains("disabled>모집 마감</button>"));
		assertEquals(!canJoin, html.contains("class=\"status-badge closed\">마감"));
	}

	@Test
	void 상세_화면은_마감_여부에_맞는_버튼을_보여준다() throws Exception {
		expectPage("OPEN", true);
		expectPage("CLOSED", false);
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
