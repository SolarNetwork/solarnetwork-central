/* ==================================================================
 * OscpInstructionSecurityAspect.java - 1/01/2027 11:45:00 pm
 *
 * Copyright 2027 SolarNetwork.net Dev Team
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License as
 * published by the Free Software Foundation; either version 2 of
 * the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA
 * 02111-1307 USA
 * ==================================================================
 */

package net.solarnetwork.central.user.oscp.aop;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.instructor.biz.InstructorBiz;
import net.solarnetwork.central.instructor.domain.Instruction;
import net.solarnetwork.central.oscp.util.OscpInstructionUtils;
import net.solarnetwork.central.security.AuthorizationSupport;

/**
 * Security enforcing AOP aspect for OSCP instructions given to
 * {@link InstructorBiz}.
 *
 * <p>
 * An OSCP instruction sends a message about any capacity group of the account
 * that owns the node of the instruction. So like for {@code UserOscpBiz}, an
 * unrestricted security policy is required. Access to the node is checked
 * elsewhere, as for all instructions.
 * </p>
 *
 * @author matt
 * @version 1.0
 * @see UserOscpSecurityAspect
 */
@Aspect
@Component
public class OscpInstructionSecurityAspect extends AuthorizationSupport {

	/**
	 * Constructor.
	 *
	 * @param nodeOwnershipDao
	 *        the node ownership DAO
	 */
	public OscpInstructionSecurityAspect(SolarNodeOwnershipDao nodeOwnershipDao) {
		super(nodeOwnershipDao);
	}

	/**
	 * Match methods that queue an instruction, for one or several nodes.
	 *
	 * @param instruction
	 *        the instruction
	 */
	@Pointcut("execution(* net.solarnetwork.central.instructor.biz.InstructorBiz.queueInstruction*(..)) && args(*,instruction)")
	public void queueInstruction(Instruction instruction) {
	}

	/**
	 * Require an unrestricted security policy to queue an OSCP instruction.
	 *
	 * @param instruction
	 *        the instruction
	 */
	@Before(value = "queueInstruction(instruction)", argNames = "instruction")
	public void queueOscpInstructionCheck(Instruction instruction) {
		if ( OscpInstructionUtils.OSCP_V20_TOPIC.equals(instruction.getTopic()) ) {
			requireUnrestrictedSecurityPolicy();
		}
	}

}
