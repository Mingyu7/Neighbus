package com.neighbus.www;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.neighbus.club.ClubDTO;
import com.neighbus.club.ClubMapper;
import com.neighbus.club.ClubService;

@SpringBootTest
class ClubCreateRollbackTests {

	private static final String NAME = "rollback_test_club";

	@Autowired
	ClubService clubService;
	@Autowired
	JdbcTemplate jdbc;
	@MockitoSpyBean
	ClubMapper clubMapper;

	@AfterEach
	void cleanup() {
		jdbc.update("DELETE FROM clubs WHERE club_name = ?", NAME);
	}

	@Test
	void 생성자_가입이_실패하면_동아리도_남지_않고_호출자에게_예외가_전달된다() {
		// 외래 키를 만족하도록 기존 동아리의 값을 빌려 쓴다
		Map<String, Object> row = jdbc.queryForMap("SELECT write_id, category, province_id, city FROM clubs LIMIT 1");
		ClubDTO club = new ClubDTO();
		club.setClubName(NAME);
		club.setClubInfo("test");
		club.setClubImageName("test.png");
		club.setWriteId((Integer) row.get("write_id"));
		club.setCategory((Integer) row.get("category"));
		club.setProvinceId((Integer) row.get("province_id"));
		club.setCity((Integer) row.get("city"));
		doThrow(new DataIntegrityViolationException("test")).when(clubMapper).addCreatorAsMember(any());

		assertAll(
				() -> assertThrows(DataIntegrityViolationException.class, () -> clubService.createClubAndAddCreator(club)),
				// 동아리 INSERT까지는 실제로 실행됐어야 롤백 검증이 의미 있다
				() -> verify(clubMapper).addCreatorAsMember(any()),
				() -> assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM clubs WHERE club_name = ?", Integer.class, NAME)));
	}
}
