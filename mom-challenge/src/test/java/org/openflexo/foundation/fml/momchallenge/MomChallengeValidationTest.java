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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;
import org.openflexo.foundation.fml.FMLObject;
import org.openflexo.foundation.fml.VirtualModel;
import org.openflexo.foundation.fml.VirtualModelLibrary;
import org.openflexo.foundation.fml.rm.CompilationUnitResource;
import org.openflexo.foundation.test.OpenflexoTestCase;
import org.openflexo.pamela.validation.ValidationError;
import org.openflexo.pamela.validation.ValidationIssue;
import org.openflexo.pamela.validation.ValidationModel;
import org.openflexo.pamela.validation.ValidationReport;
import org.openflexo.pamela.validation.ValidationWarning;
import org.openflexo.ta.csv.CSVTechnologyAdapter;
import org.openflexo.ta.json.JSONTechnologyAdapter;
import org.openflexo.technologyadapter.docx.DocXTechnologyAdapter;
import org.openflexo.technologyadapter.owl.OWLTechnologyAdapter;

/**
 * Checks that every VirtualModel of the MoM Challenge resource center is FML-valid: loading it raises no validation error.
 *
 * A script only reports the first binding it cannot resolve, at run time; this test lists all of them, with their place.
 *
 * @author sylvain
 */
public class MomChallengeValidationTest extends OpenflexoTestCase {

	static final String RC_BASE_URI = "http://openflexo.org/mom-challenge/";

	@Test
	public void everyVirtualModelIsFMLValid() throws Exception {
		instanciateTestServiceManager(OWLTechnologyAdapter.class, JSONTechnologyAdapter.class, CSVTechnologyAdapter.class,
				DocXTechnologyAdapter.class);
		VirtualModelLibrary vmLibrary = serviceManager.getVirtualModelLibrary();
		assertNotNull(vmLibrary);

		List<String> uris = new ArrayList<>();
		for (CompilationUnitResource resource : serviceManager.getResourceManager().getRegisteredResources(CompilationUnitResource.class)) {
			if (resource.getURI() != null && resource.getURI().startsWith(RC_BASE_URI)) {
				uris.add(resource.getURI());
			}
		}
		assertFalse("No VirtualModel found in the resource center " + RC_BASE_URI, uris.isEmpty());

		List<String> invalid = new ArrayList<>();
		for (String uri : uris) {
			int errors = validate(vmLibrary, uri);
			if (errors > 0) {
				invalid.add(uri + " (" + errors + " errors)");
			}
		}
		assertEquals("VirtualModels with FML validation errors: " + invalid, 0, invalid.size());
	}

	private static int validate(VirtualModelLibrary vmLibrary, String vmURI) throws Exception {
		VirtualModel vm = vmLibrary.getVirtualModel(vmURI);
		assertNotNull("VirtualModel not found by URI " + vmURI, vm);

		// A ParseException leaves an EMPTY compilation unit behind, which then validates with zero
		// errors - so "0 errors" alone proves nothing. Demand that something actually got parsed.
		assertFalse("VirtualModel " + vm.getName() + " declares nothing: it most likely failed to PARSE "
				+ "(look for 'ParserException token:... line:N' in the log). A failed parse validates clean.",
				vm.getAllFlexoConcepts().isEmpty() && vm.getFlexoBehaviours().isEmpty());

		ValidationModel validationModel = vmLibrary.getFMLValidationModel();
		ValidationReport report = validationModel.validate(vm.getCompilationUnit());

		System.out.println("Validation of " + vm.getName() + ": errors=" + report.getErrorsCount() + " warnings="
				+ report.getWarningsCount());
		for (ValidationIssue<?, ?> issue : report.getAllIssues()) {
			String kind = issue instanceof ValidationError ? "ERROR" : issue instanceof ValidationWarning ? "WARNING" : "INFO";
			System.out.println("  [" + kind + "] " + validationModel.localizedIssueMessage(issue) + "  >> " + describe(issue.getValidable()));
		}
		return report.getErrorsCount();
	}

	private static String describe(Object o) {
		if (o instanceof FMLObject) {
			return o.getClass().getSimpleName() + " : " + ((FMLObject) o).getStringRepresentation();
		}
		return String.valueOf(o);
	}
}
