package com.neighbus.www;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.test.web.servlet.MockMvc;

import com.neighbus.account.AccountDTO;

@SpringBootTest
@AutoConfigureMockMvc
class AdminApiAccessTests {

	@Autowired
	MockMvc mockMvc;

	private void expect(int grade, String path, int status) throws Exception {
		AccountDTO account = new AccountDTO();
		account.setGrade(grade);
		var auth = new UsernamePasswordAuthenticationToken(account, null, account.getAuthorities());
		mockMvc.perform(get(path).sessionAttr("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(auth)))
				.andExpect(status().is(status));
	}

	@Test
	void 일반_회원은_관리자_API에_접근할_수_없다() throws Exception {
		expect(1, "/api/admin/users", 403);
		expect(1, "/api/inquiry/admin/list", 403);
	}

	@Test
	void 일반_회원도_공지_목록은_볼_수_있다() throws Exception {
		expect(1, "/api/admin/notices", 200);
	}

	@Test
	void 관리자는_관리자_API에_접근할_수_있다() throws Exception {
		expect(0, "/api/admin/users", 200);
		expect(0, "/api/inquiry/admin/list", 200);
	}
}
