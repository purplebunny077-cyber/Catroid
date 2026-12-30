/*
 * Catroid: An on-device visual programming system for Android devices
 * Copyright (C) 2010-2026 The Catrobat Team
 * (<http://developer.catrobat.org/credits>)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * An additional term exception under section 7 of the GNU Affero
 * General Public License, version 3, is available at
 * http://developer.catrobat.org/license_additional_term
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package org.catrobat.catroid.ui.fragment

import android.Manifest.permission
import android.app.Activity
import android.content.DialogInterface
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import org.catrobat.catroid.io.asynctask.ProjectSaver
import android.provider.OpenableColumns
import android.provider.DocumentsContract
import android.text.Editable
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.chip.Chip
import org.catrobat.catroid.ProjectManager
import org.catrobat.catroid.R
import org.catrobat.catroid.common.Constants
import org.catrobat.catroid.common.Nameable
import org.catrobat.catroid.common.ProjectData
import org.catrobat.catroid.common.ScreenModes
import org.catrobat.catroid.content.Project
import org.catrobat.catroid.databinding.FragmentProjectOptionsBinding
import org.catrobat.catroid.io.StorageOperations
import org.catrobat.catroid.io.XstreamSerializer
import org.catrobat.catroid.io.asynctask.ProjectExporter
import org.catrobat.catroid.io.asynctask.saveProjectSerial
import org.catrobat.catroid.merge.NewProjectNameTextWatcher
import org.catrobat.catroid.ui.BottomBar.hideBottomBar
import org.catrobat.catroid.ui.PROJECT_DIR
import org.catrobat.catroid.ui.ProjectRenameHelper
import org.catrobat.catroid.ui.ProjectUploadActivity
import org.catrobat.catroid.ui.runtimepermissions.RequiresPermissionTask
import org.catrobat.catroid.utils.ToastUtil
import org.catrobat.catroid.utils.notifications.StatusBarNotificationManager
import org.koin.android.ext.android.inject
import java.io.File
import java.io.IOException

class ProjectOptionsFragment : Fragment() {

    private val projectManager: ProjectManager by inject()
    private var _binding: FragmentProjectOptionsBinding? = null
    private val binding get() = _binding!!
    private var project: Project? = null
    private var sceneName: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProjectOptionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setHasOptionsMenu(true)
        (requireActivity() as AppCompatActivity).supportActionBar?.setTitle(R.string.project_options)

        project = projectManager.currentProject
        sceneName = projectManager.currentlyEditedScene.name

        setupNameInputLayout()
        setupDescriptionInputLayout()
        setupNotesAndCreditsInputLayout()
        addTags()
        setupProjectAspectRatio()
        setupProjectSaveExternal()
        setupProjectUpload()
        setupProjectMoreDetails()
        setupProjectOptionDelete()
        setupAddons()

        hideBottomBar(requireActivity())
    }

    private fun setupNameInputLayout() {
        binding.projectOptionsNameLayout.editText?.apply {
            setText(project?.name)
            addTextChangedListener(object : NewProjectNameTextWatcher<Nameable>() {
                override fun afterTextChanged(s: Editable?) {
                    val error = if (s.toString() != project!!.name) {
                        validateInput(s.toString(), getContext())
                    } else {
                        null
                    }
                    binding.projectOptionsNameLayout.error = error
                }
            })
        }
    }

    private fun setupDescriptionInputLayout() {
        binding.projectOptionsDescriptionLayout.editText?.setText(project?.description)
    }

    private fun setupNotesAndCreditsInputLayout() {
        binding.projectOptionsNotesAndCreditsLayout.editText?.setText(project?.notesAndCredits)
    }

    private fun addTags() {
        binding.chipGroupTags.removeAllViews()
        val tags = project!!.tags

        if (tags.size == 1 && tags[0].isEmpty()) {
            binding.tags.visibility = View.GONE
            return
        }
        binding.tags.visibility = View.VISIBLE
        for (tag in tags) {
            val chip = Chip(context)
            chip.text = tag
            chip.isClickable = false
            binding.chipGroupTags.addView(chip)
        }
    }

    private fun setupProjectAspectRatio() {
        binding.projectOptionsAspectRatio.apply {
            isChecked = project?.screenMode == ScreenModes.MAXIMIZE
            setOnCheckedChangeListener { _, isChecked ->
                handleAspectRatioChecked(isChecked)
            }
        }
    }

    private fun setupProjectSaveExternal() {
        binding.projectOptionsSaveExternal.setOnClickListener {
            exportProject()
        }
    }

    private fun setupProjectUpload() {
        binding.projectOptionsUpload.setOnClickListener {
            saveProject()
            project?.let {
                val intent = Intent(requireContext(), ProjectUploadActivity::class.java)
                intent.putExtra(PROJECT_DIR, it.directory.absolutePath)
                startActivity(intent)
            }
        }
    }

    private fun setupProjectMoreDetails() {
        binding.projectOptionsMoreDetails.setOnClickListener {
            moreDetails()
        }
    }

    private fun setupProjectOptionDelete() {
        binding.projectOptionsDelete.setOnClickListener {
            handleDeleteButtonPressed()
        }
    }

    private fun setupAddons() {
        binding.uwuAddonsImportar.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            intent.addCategory(Intent.CATEGORY_OPENABLE)
            intent.type = "*/*"
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            startActivityForResult(intent, REQUEST_ADDON)
        }
        binding.uwuAddonsVer.setOnClickListener { mostrarAddons() }
        binding.uwuExportarApk.setOnClickListener {
            val atual = project ?: return@setOnClickListener
            ProjectSaver(atual, requireContext()).saveProjectAsync()
            org.catrobat.catroid.uwu.UwuTelaExportar.mostrar(
                requireContext(), atual.directory, atual.name
            ) { intent, pedido -> startActivityForResult(intent, pedido) }
        }
        binding.uwuPluginsProjeto.setOnClickListener {
            try {
                escolherPlugins()
            } catch (erro: Throwable) {
                AlertDialog.Builder(requireContext())
                    .setTitle("Erro nos plugins")
                    .setMessage(Log.getStackTraceString(erro))
                    .setPositiveButton(R.string.ok, null)
                    .show()
            }
        }
    }

    private fun escolherPlugins() {
        val todos = org.catrobat.catroid.uwu.UwuPlugins.todos(requireContext())
        val ligados = org.catrobat.catroid.uwu.UwuPlugins.doProjeto()
        val marcados = BooleanArray(todos.size) { todos[it].id in ligados }
        AlertDialog.Builder(requireContext())
            .setTitle("Plugins deste projeto")
            .setMultiChoiceItems(todos.map { it.nome }.toTypedArray(), marcados) { _, i, marcado ->
                if (marcado) ligados.add(todos[i].id) else ligados.remove(todos[i].id)
            }
            .setPositiveButton(R.string.ok) { _, _ ->
                org.catrobat.catroid.uwu.UwuPlugins.salvarDoProjeto(ligados)
            }
            .show()
    }

    private fun pastaAddons(): File? = project?.let { File(it.directory, "addons") }

    private fun importarAddon(origem: Uri) {
        val pasta = pastaAddons() ?: return
        try {
            var nome = "addon"
            requireContext().contentResolver.query(origem, null, null, null, null)?.use {
                val coluna = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (coluna >= 0 && it.moveToFirst()) nome = it.getString(coluna)
            }
            nome = nome.replace('/', '_')
            pasta.mkdirs()
            requireContext().contentResolver.openInputStream(origem)?.use { entrada ->
                File(pasta, nome).outputStream().use { saida -> entrada.copyTo(saida) }
            }
            ToastUtil.showSuccess(requireContext(), "Importado: $nome")
        } catch (exception: IOException) {
            Log.e(TAG, Log.getStackTraceString(exception))
            ToastUtil.showSuccess(requireContext(), "Não consegui importar")
        }
    }

    private fun mostrarAddons() {
        val arquivos = pastaAddons()?.listFiles()?.sortedBy { it.name }.orEmpty()
        val janela = AlertDialog.Builder(requireContext()).setTitle("Addons (toque para apagar)")
        if (arquivos.isEmpty()) {
            janela.setMessage("Nenhum addon ainda")
        } else {
            janela.setItems(arquivos.map { it.name }.toTypedArray()) { _, posicao ->
                val arquivo = arquivos[posicao]
                AlertDialog.Builder(requireContext())
                    .setTitle("Apagar ${arquivo.name}?")
                    .setPositiveButton(R.string.yes) { _, _ -> arquivo.delete() }
                    .setNegativeButton(R.string.no, null)
                    .show()
            }
        }
        janela.setNegativeButton(R.string.ok, null).show()
    }

    private fun handleAspectRatioChecked(checked: Boolean) {
        project?.screenMode = if (checked) {
            ScreenModes.MAXIMIZE
        } else {
            ScreenModes.STRETCH
        }
    }

    private fun handleDeleteButtonPressed() {
        project ?: return

        val projectData = ProjectData(
            project!!.name,
            project!!.directory,
            project!!.catrobatLanguageVersion,
            project!!.hasScene()
        )
        AlertDialog.Builder(requireContext())
            .setTitle(resources.getQuantityString(R.plurals.delete_projects, 1))
            .setMessage(R.string.dialog_confirm_delete)
            .setPositiveButton(R.string.yes) { _: DialogInterface?, _: Int ->
                deleteProject(
                    projectData
                )
            }
            .setNegativeButton(R.string.no, null)
            .setCancelable(false)
            .show()
    }

    override fun onPrepareOptionsMenu(menu: Menu) {
        for (index in 0 until menu.size()) {
            menu.getItem(index).isVisible = false
        }
        super.onPrepareOptionsMenu(menu)
    }

    override fun onPause() {
        saveProject()
        super.onPause()
    }

    private fun saveProject() {
        project ?: return
        setProjectName()
        saveDescription()
        saveCreditsAndNotes()
        saveProjectSerial(project, requireContext())
    }

    override fun onResume() {
        super.onResume()

        projectManager.currentProject = project
        binding.projectOptionsNameLayout.editText?.setText(project?.name)
        setupDescriptionInputLayout()
        setupNotesAndCreditsInputLayout()

        addTags()
        hideBottomBar(requireActivity())
    }

    private fun setProjectName() {
        val name = binding.projectOptionsNameLayout.editText?.text.toString().trim()
        project ?: return

        if (project!!.name != name) {
            val renamedDirectory = ProjectRenameHelper.renameProject(
                requireContext(), project!!.directory, project!!.name, name
            )
            if (renamedDirectory == null) {
                Log.e(TAG, "Renaming project failed!")
                ToastUtil.showError(requireContext(), R.string.error_rename_project)
                return
            }
            project = projectManager.currentProject
            projectManager.currentlyEditedScene = project!!.getSceneByName(sceneName)
        }
    }

    fun saveDescription() {
        val description = binding.projectOptionsDescriptionLayout.editText?.text.toString().trim()
        if (project?.description == null || project?.description != description) {
            project?.description = description
            if (!XstreamSerializer.getInstance().saveProject(project)) {
                ToastUtil.showError(activity, R.string.error_set_description)
            }
        }
    }

    fun saveCreditsAndNotes() {
        val notesAndCredits = binding.projectOptionsNotesAndCreditsLayout.editText
            ?.text.toString().trim()
        if (project?.notesAndCredits == null || project?.notesAndCredits != notesAndCredits) {
            project?.notesAndCredits = notesAndCredits
            if (!XstreamSerializer.getInstance().saveProject(project)) {
                ToastUtil.showError(requireContext(), R.string.error_set_notes_and_credits)
            }
        }
    }

    private fun exportProject() {
        saveProject()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            exportUsingSystemFilePicker()
        } else {
            exportToExternalMemory()
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    private fun exportUsingSystemFilePicker() {
        val fileName = project?.name + Constants.CATROBAT_EXTENSION
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
        intent.addCategory(Intent.CATEGORY_OPENABLE)
        intent.putExtra(Intent.EXTRA_TITLE, fileName)
        intent.type = "*/*"
        intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, Environment.DIRECTORY_DOWNLOADS)
        val title = requireContext().getString(R.string.export_project)
        startActivityForResult(Intent.createChooser(intent, title), REQUEST_EXPORT_PROJECT)
    }

    private fun exportToExternalMemory() {
        object : RequiresPermissionTask(
            PERMISSIONS_REQUEST_EXPORT_TO_EXTERNAL_STORAGE,
            listOf(permission.WRITE_EXTERNAL_STORAGE, permission.READ_EXTERNAL_STORAGE),
            R.string.runtime_permission_general
        ) {
            override fun task() {
                val fileName = project?.name + Constants.CATROBAT_EXTENSION
                val projectZip = File(Constants.DOWNLOAD_DIRECTORY, fileName)
                Constants.DOWNLOAD_DIRECTORY.mkdirs()
                if (!Constants.DOWNLOAD_DIRECTORY.isDirectory) {
                    return
                }
                if (projectZip.exists()) {
                    projectZip.delete()
                }
                val projectDestination = Uri.fromFile(projectZip)
                startAsyncProjectExport(projectDestination)
            }
        }.execute(requireActivity())
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        data ?: return
        if (requestCode in org.catrobat.catroid.uwu.UwuTelaExportar.SALVAR_APK..
            org.catrobat.catroid.uwu.UwuTelaExportar.ABRIR_CHAVE
        ) {
            val uri = data.data
            if (resultCode == Activity.RESULT_OK && uri != null) {
                org.catrobat.catroid.uwu.UwuTelaExportar.resultado(requireContext(), requestCode, uri)
            }
            return
        }
        if (requestCode == REQUEST_ADDON && resultCode == Activity.RESULT_OK) {
            val varios = data.clipData
            if (varios != null) {
                for (i in 0 until varios.itemCount) importarAddon(varios.getItemAt(i).uri)
            } else {
                data.data?.let { importarAddon(it) }
            }
        }
        if (requestCode == REQUEST_EXPORT_PROJECT && resultCode == Activity.RESULT_OK) {
            val projectDestination = data.data ?: return
            startAsyncProjectExport(projectDestination)
        }
    }

    private fun startAsyncProjectExport(projectDestination: Uri) {
        project?.let {
            val notificationData = StatusBarNotificationManager(requireContext())
                .createSaveProjectToExternalMemoryNotification(
                    requireContext(),
                    projectDestination,
                    it.name
                )
            ProjectExporter(
                it.directory, projectDestination, notificationData, requireContext()
            ).exportProjectToExternalStorageAsync()
        }
    }

    private fun moreDetails() {
        val fragment = ProjectDetailsFragment()
        val args = Bundle()
        project?.let {
            val projectData = ProjectData(
                it.name,
                it.directory,
                it.catrobatLanguageVersion,
                it.hasScene()
            )
            args.putSerializable(ProjectDetailsFragment.SELECTED_PROJECT_KEY, projectData)
        }
        fragment.arguments = args
        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment, ProjectDetailsFragment.TAG)
            .addToBackStack(ProjectDetailsFragment.TAG).commit()
    }

    private fun deleteProject(selectedProject: ProjectData) {
        try {
            StorageOperations.deleteDir(selectedProject.directory)
        } catch (exception: IOException) {
            Log.e(TAG, Log.getStackTraceString(exception))
        }
        ToastUtil.showSuccess(
            requireContext(),
            resources.getQuantityString(R.plurals.deleted_projects, 1, 1)
        )
        project = null
        projectManager.currentProject = project
        requireActivity().onBackPressed()
    }

    companion object {
        val TAG: String = ProjectOptionsFragment::class.java.simpleName

        private const val PERMISSIONS_REQUEST_EXPORT_TO_EXTERNAL_STORAGE = 802
        private const val REQUEST_EXPORT_PROJECT = 10
        private const val REQUEST_ADDON = 11
    }
}
