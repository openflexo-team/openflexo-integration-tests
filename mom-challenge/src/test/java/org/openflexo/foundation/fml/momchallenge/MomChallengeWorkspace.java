/**
 *
 * Copyright (c) 2026, Openflexo
 *
 * This file is part of OpenFlexo integration tests.
 *
 * Openflexo is dual-licensed under the European Union Public License (EUPL, either
 * version 1.1 of the License, or any later version ), which is available at
 * https://joinup.ec.europa.eu/software/page/eupl/licence-eupl
 * and the GNU General Public License (GPL, either version 3 of the License, or any
 * later version), which is available at http://www.gnu.org/licenses/gpl.html .
 *
 * You can redistribute it and/or modify under the terms of either of these licenses
 *
 * If you choose to redistribute it and/or modify under the terms of the GNU GPL, you
 * must include the following additional permission.
 *
 *          Additional permission under GNU GPL version 3 section 7
 *
 *          If you modify this Program, or any covered work, by linking or
 *          combining it with software containing parts covered by the terms
 *          of EPL 1.0, the licensors of this Program grant you additional permission
 *          to convey the resulting work. *
 *
 * This software is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE.
 *
 * See http://www.openflexo.org/license.html for details.
 *
 *
 * Please contact Openflexo (openflexo-contacts@openflexo.org)
 * or visit www.openflexo.org if you need additional information.
 *
 */

package org.openflexo.foundation.fml.momchallenge;

import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import org.openflexo.foundation.FlexoServiceManager;
import org.openflexo.foundation.resource.DirectoryResourceCenter;

/**
 * The workspace the scripts of the MoM Challenge work in: a temporary resource center of base URI {@value #WORKSPACE_URI},
 * filled from the challenge inputs as downloaded ({@code inputs/github}) - the baseline v1 under {@code v1/}, the v2 state
 * expected by the organisers under {@code expected/}.
 *
 * Scripts change and save the artefacts, so each one gets a fresh workspace and the inputs are never written. The v2
 * catalogue is not copied: an ontology is registered under its own URI, and v1 and v2 share it.
 *
 * @author sylvain
 */
public class MomChallengeWorkspace {

	/** Base URI of the workspace resource center */
	public static final String WORKSPACE_URI = "http://openflexo.org/mom-challenge/workspace";

	/** The challenge inputs, relative to the project directory (the working directory of the tests) */
	public static final File INPUTS = new File("inputs/github");

	/** The artefacts of a state of the challenge: engineering role, file */
	public static final String[][] ARTEFACTS = { { "manufacturer", "catalogue.owl" }, { "systems_engineer", "bom.json" },
			{ "communications_engineer", "comm-network.json" }, { "requirements_engineer", "requirements.csv" },
			{ "verification_engineer", "report.docx" } };

	private final File directory;

	/**
	 * Fill a new temporary directory with copies of the challenge inputs, and register it as a resource center of the
	 * supplied service manager under {@value #WORKSPACE_URI}
	 */
	public MomChallengeWorkspace(FlexoServiceManager serviceManager) throws IOException {
		directory = Files.createTempDirectory("mom-challenge-workspace").toFile();
		directory.deleteOnExit();
		for (String[] artefact : ARTEFACTS) {
			copy(input("v1", artefact[1]), new File(directory, "v1/" + artefact[1]));
			if (!artefact[1].endsWith(".owl")) {
				copy(input("v2", artefact[1]), new File(directory, "expected/" + artefact[1]));
			}
		}
		DirectoryResourceCenter rc = DirectoryResourceCenter.instanciateNewDirectoryResourceCenter(directory,
				serviceManager.getResourceCenterService());
		rc.setDefaultBaseURI(WORKSPACE_URI);
		serviceManager.getResourceCenterService().addToResourceCenters(rc);
	}

	/** The file of the workspace holding an artefact of the baseline, as the scripts left it */
	public File working(String fileName) {
		return new File(directory, "v1/" + fileName);
	}

	/** An artefact of the challenge inputs, in a state ("v1" or "v2") */
	public static File input(String state, String fileName) {
		for (String[] artefact : ARTEFACTS) {
			if (artefact[1].equals(fileName)) {
				return new File(INPUTS, state + "/" + artefact[0] + "/" + fileName);
			}
		}
		throw new IllegalArgumentException("Not an artefact of the challenge: " + fileName);
	}

	private static void copy(File from, File to) throws IOException {
		assertTrue("Missing challenge input " + from.getAbsolutePath(), from.exists());
		to.getParentFile().mkdirs();
		Files.copy(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
	}
}
