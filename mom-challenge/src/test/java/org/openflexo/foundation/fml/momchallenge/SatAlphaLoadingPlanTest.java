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
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.Test;
import org.openflexo.foundation.fml.cli.CommandInterpreter;
import org.openflexo.foundation.fml.cli.command.FMLScript;
import org.openflexo.foundation.fml.cli.command.fml.FMLAssertException;
import org.openflexo.foundation.fml.cli.test.FMLScriptParserTestCase;
import org.openflexo.foundation.fml.rm.CompilationUnitResource;
import org.openflexo.foundation.resource.FlexoResource;
import org.openflexo.foundation.resource.ResourceLoadingCancelledException;
import org.openflexo.foundation.resource.ResourceLoadingPlan;
import org.openflexo.foundation.task.FlexoTask;
import org.openflexo.foundation.task.FlexoTask.TaskStatus;
import org.openflexo.foundation.task.FlexoTaskManager;
import org.openflexo.foundation.technologyadapter.TechnologyAdapter;
import org.openflexo.rm.Resource;
import org.openflexo.rm.ResourceLocator;
import org.openflexo.ta.csv.CSVTechnologyAdapter;
import org.openflexo.ta.json.JSONTechnologyAdapter;
import org.openflexo.technologyadapter.docx.DocXTechnologyAdapter;
import org.openflexo.technologyadapter.owl.OWLTechnologyAdapter;

/**
 * Opening `SatAlpha` as the application does (a {@link ResourceLoadingPlan}), with none of the technologies of its dependencies active:
 * JSON, DocX, CSV and OWL are activated in the background while its five dependencies load, each unit waiting only for the technologies
 * it needs. The federation must then be the one the baseline script expects (`T1_Baseline.fmlscript`).
 * 
 * @author sylvain
 */
public class SatAlphaLoadingPlanTest extends FMLScriptParserTestCase {

	@Test
	public void loadingWithTechnologiesActivatedInTheBackground() throws Exception {
		// A first service manager writes the metadata of the units (the copies of the build have no metadata written for their
		// contents: their scan parses them, and parsing a unit activates its technologies); the second one reads them, as the
		// application does from its second start, and activates nothing
		instanciateTestServiceManager();
		instanciateTestServiceManager();
		new MomChallengeWorkspace(serviceManager);
		List<TechnologyAdapter<?>> technologies = List.of(
				serviceManager.getTechnologyAdapterService().getTechnologyAdapter(JSONTechnologyAdapter.class),
				serviceManager.getTechnologyAdapterService().getTechnologyAdapter(DocXTechnologyAdapter.class),
				serviceManager.getTechnologyAdapterService().getTechnologyAdapter(CSVTechnologyAdapter.class),
				serviceManager.getTechnologyAdapterService().getTechnologyAdapter(OWLTechnologyAdapter.class));
		for (TechnologyAdapter<?> ta : technologies) {
			assertFalse(ta.getName() + " is already active: nothing would be activated in the background", ta.isActivated());
		}

		CompilationUnitResource satAlpha = (CompilationUnitResource) serviceManager.getResourceManager()
				.getResource("http://openflexo.org/mom-challenge/FML/SatAlpha.fml");
		assertNotNull(satAlpha);
		ResourceLoadingPlan plan = ResourceLoadingPlan.compute(satAlpha);
		assertTrue(plan.getTechnologyAdapters().toString(), plan.getTechnologyAdapters().containsAll(technologies));
		List<FlexoResource<?>> steps = plan.getResources();
		assertEquals(steps.toString(), 6, steps.size());
		assertEquals(satAlpha, steps.get(5));

		// When each step runs, and in which thread
		Map<FlexoTask, long[]> times = new ConcurrentHashMap<>();
		Map<FlexoTask, String> threads = new ConcurrentHashMap<>();
		PropertyChangeListener stepListener = evt -> {
			FlexoTask task = (FlexoTask) evt.getSource();
			if (FlexoTask.TASK_STATUS_PROPERTY.equals(evt.getPropertyName())) {
				long[] t = times.computeIfAbsent(task, k -> new long[2]);
				if (evt.getNewValue() == TaskStatus.RUNNING) {
					t[0] = System.nanoTime();
					threads.put(task, Thread.currentThread().getName());
				}
				else {
					t[1] = System.nanoTime();
				}
			}
		};
		List<FlexoTask> followed = new CopyOnWriteArrayList<>();
		PropertyChangeListener managerListener = evt -> {
			if (FlexoTaskManager.FOLLOWED_TASKS_PROPERTY.equals(evt.getPropertyName()) && evt.getNewValue() instanceof FlexoTask) {
				FlexoTask task = (FlexoTask) evt.getNewValue();
				followed.add(task);
				task.getPropertyChangeSupport().addPropertyChangeListener(stepListener);
			}
		};
		serviceManager.getTaskManager().getPropertyChangeSupport().addPropertyChangeListener(managerListener);
		try {
			plan.execute();
		} finally {
			serviceManager.getTaskManager().getPropertyChangeSupport().removePropertyChangeListener(managerListener);
		}

		// The units are loaded in this thread, the technologies (some of them at least) in the background, at the same time
		String loadingThread = Thread.currentThread().getName();
		List<FlexoTask> backgroundActivations = new ArrayList<>();
		List<FlexoTask> loadings = new ArrayList<>();
		for (FlexoTask task : followed) {
			assertEquals(task.toString(), TaskStatus.FINISHED, task.getTaskStatus());
			if ("LoadResource".equals(task.getTaskId())) {
				assertEquals(task.toString(), loadingThread, threads.get(task));
				loadings.add(task);
			}
			else if (!loadingThread.equals(threads.get(task))) {
				backgroundActivations.add(task);
			}
		}
		assertEquals(followed.toString(), 10, followed.size());
		assertFalse("No technology was activated in the background: " + threads, backgroundActivations.isEmpty());
		// Whether an activation and a loading overlapped in time depends on the machine: it is printed, not asserted
		for (FlexoTask activation : backgroundActivations) {
			for (FlexoTask loading : loadings) {
				long[] a = times.get(activation), l = times.get(loading);
				if (a != null && l != null && a[0] < l[1] && l[0] < a[1]) {
					System.out.println(activation.getTaskTitle() + " in the background while " + loading.getTaskTitle());
				}
			}
		}

		for (TechnologyAdapter<?> ta : technologies) {
			assertTrue(ta.getName() + " not active after the loading", ta.isActivated());
		}
		for (FlexoResource<?> step : steps) {
			assertTrue(step + " not loaded", step.isLoaded());
			assertFalse(step + " modified by its loading", step.getLoadedResourceData().isModified());
		}
		assertTrue(serviceManager.getTaskManager().getFollowedTasks().isEmpty());

		CommandInterpreter commandInterpreter = new CommandInterpreter(serviceManager, System.in, System.out, System.err, HOME_DIR);
		Resource script = ResourceLocator.locateResource("AutomatedTests/T1_Baseline.fmlscript");
		assertNotNull(script);
		FMLScript fmlScript = parseFMLScript(script, commandInterpreter);
		try {
			fmlScript.execute();
		} catch (FMLAssertException e) {
			fail(e.getMessage());
		}
	}

	/**
	 * A loading interrupted before its first step (the task running it is cancelled) stops, loads nothing, and leaves no step in the
	 * task panel
	 */
	@Test
	public void interruptedLoadingLeavesNoStep() throws Exception {
		instanciateTestServiceManager();
		instanciateTestServiceManager();
		new MomChallengeWorkspace(serviceManager);
		CompilationUnitResource satAlpha = (CompilationUnitResource) serviceManager.getResourceManager()
				.getResource("http://openflexo.org/mom-challenge/FML/SatAlpha.fml");
		ResourceLoadingPlan plan = ResourceLoadingPlan.compute(satAlpha);
		assertFalse("Nothing to activate: the first step would not be an activation", plan.getTechnologyAdapters().isEmpty());

		Thread.currentThread().interrupt();
		try {
			plan.execute();
			fail("An interrupted loading must stop");
		} catch (ResourceLoadingCancelledException e) {
			// Expected
		} finally {
			// Clears the interruption, for what follows in this thread
			Thread.interrupted();
		}
		assertFalse(satAlpha.isLoaded());
		// An activation the background task had already started ends by itself, and leaves the panel then
		long end = System.currentTimeMillis() + 60000;
		while (!serviceManager.getTaskManager().getFollowedTasks().isEmpty() && System.currentTimeMillis() < end) {
			Thread.sleep(100);
		}
		assertTrue(serviceManager.getTaskManager().getFollowedTasks().toString(),
				serviceManager.getTaskManager().getFollowedTasks().isEmpty());
	}
}
