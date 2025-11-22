package ma.projet.restclient

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import ma.projet.restclient.adapter.CompteAdapter
import ma.projet.restclient.entities.Compte
import ma.projet.restclient.repository.CompteRepository
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Calendar

class MainActivity : AppCompatActivity(), CompteAdapter.OnDeleteClickListener,
    CompteAdapter.OnUpdateClickListener {
    private var recyclerView: RecyclerView? = null
    private var adapter: CompteAdapter? = null
    private var formatGroup: RadioGroup? = null
    private var addbtn: FloatingActionButton? = null

    @Override
    protected fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        setupRecyclerView()
        setupFormatSelection()
        setupAddButton()

        loadData("JSON")
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.recyclerView)
        formatGroup = findViewById(R.id.formatGroup)
        addbtn = findViewById(R.id.fabAdd)
    }

    private fun setupRecyclerView() {
        recyclerView.setLayoutManager(LinearLayoutManager(this))
        adapter = CompteAdapter(this, this)
        recyclerView.setAdapter(adapter)
    }

    private fun setupFormatSelection() {
        formatGroup.setOnCheckedChangeListener({ group, checkedId ->
            val format: String = if (checkedId === R.id.radioJson) "JSON" else "XML"
            loadData(format)
        })
    }

    private fun setupAddButton() {
        addbtn.setOnClickListener({ v -> showAddCompteDialog() })
    }

    private fun showAddCompteDialog() {
        val builder: AlertDialog.Builder = Builder(this@MainActivity)
        val dialogView: View = getLayoutInflater().inflate(R.layout.dialog_add_compte, null)

        val etSolde: EditText = dialogView.findViewById(R.id.etSolde)
        val typeGroup: RadioGroup = dialogView.findViewById(R.id.typeGroup)

        builder.setView(dialogView)
            .setTitle("Ajouter un compte")
            .setPositiveButton("Ajouter", { dialog, which ->
                val solde: String = etSolde.getText().toString()
                val type: String = if (typeGroup.getCheckedRadioButtonId() === R.id.radioCourant)
                    "COURANT"
                else
                    "EPARGNE"

                val formattedDate: String = currentDateFormatted
                val compte: Compte = Compte(null, Double.parseDouble(solde), type, formattedDate)
                addCompte(compte)
            })
            .setNegativeButton("Annuler", null)

        val dialog: AlertDialog = builder.create()
        dialog.show()
    }

    private val currentDateFormatted: String
        get() {
            val calendar: Calendar = Calendar.getInstance()
            val formatter: SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd")
            return formatter.format(calendar.getTime())
        }

    private fun addCompte(compte: Compte) {
        val compteRepository: CompteRepository = CompteRepository("JSON")
        compteRepository.addCompte(compte, object : Callback<Compte?>() {
            @Override
            fun onResponse(call: Call<Compte?>?, response: Response<Compte?>) {
                if (response.isSuccessful()) {
                    showToast("Compte ajouté")
                    loadData("JSON")
                }
            }

            @Override
            fun onFailure(call: Call<Compte?>?, t: Throwable?) {
                showToast("Erreur lors de l'ajout")
            }
        })
    }

    private fun loadData(format: String) {
        val compteRepository: CompteRepository = CompteRepository(format)
        compteRepository.getAllCompte(object : Callback<List<Compte?>?>() {
            @Override
            fun onResponse(call: Call<List<Compte?>?>?, response: Response<List<Compte?>?>) {
                if (response.isSuccessful() && response.body() != null) {
                    val comptes: List<Compte> = response.body()
                    runOnUiThread({ adapter.updateData(comptes) })
                }
            }

            @Override
            fun onFailure(call: Call<List<Compte?>?>?, t: Throwable) {
                showToast("Erreur: " + t.getMessage())
            }
        })
    }

    @Override
    fun onUpdateClick(compte: Compte) {
        showUpdateCompteDialog(compte)
    }

    private fun showUpdateCompteDialog(compte: Compte) {
        val builder: AlertDialog.Builder = Builder(this@MainActivity)
        val dialogView: View = getLayoutInflater().inflate(R.layout.dialog_add_compte, null)

        val etSolde: EditText = dialogView.findViewById(R.id.etSolde)
        val typeGroup: RadioGroup = dialogView.findViewById(R.id.typeGroup)
        etSolde.setText(String.valueOf(compte.getSolde()))
        if (compte.getType().equalsIgnoreCase("COURANT")) {
            typeGroup.check(R.id.radioCourant)
        } else if (compte.getType().equalsIgnoreCase("EPARGNE")) {
            typeGroup.check(R.id.radioEpargne)
        }

        builder.setView(dialogView)
            .setTitle("Modifier un compte")
            .setPositiveButton("Modifier", { dialog, which ->
                val solde: String = etSolde.getText().toString()
                val type: String = if (typeGroup.getCheckedRadioButtonId() === R.id.radioCourant)
                    "COURANT"
                else
                    "EPARGNE"
                compte.setSolde(Double.parseDouble(solde))
                compte.setType(type)
                updateCompte(compte)
            })
            .setNegativeButton("Annuler", null)

        val dialog: AlertDialog = builder.create()
        dialog.show()
    }

    private fun updateCompte(compte: Compte) {
        val compteRepository: CompteRepository = CompteRepository("JSON")
        compteRepository.updateCompte(compte.getId(), compte, object : Callback<Compte?>() {
            @Override
            fun onResponse(call: Call<Compte?>?, response: Response<Compte?>) {
                if (response.isSuccessful()) {
                    showToast("Compte modifié")
                    loadData("JSON")
                }
            }

            @Override
            fun onFailure(call: Call<Compte?>?, t: Throwable?) {
                showToast("Erreur lors de la modification")
            }
        })
    }

    @Override
    fun onDeleteClick(compte: Compte) {
        showDeleteConfirmationDialog(compte)
    }

    private fun showDeleteConfirmationDialog(compte: Compte) {
        Builder(this)
            .setTitle("Confirmation")
            .setMessage("Voulez-vous vraiment supprimer ce compte ?")
            .setPositiveButton("Oui", { dialog, which -> deleteCompte(compte) })
            .setNegativeButton("Non", null)
            .show()
    }

    private fun deleteCompte(compte: Compte) {
        val compteRepository: CompteRepository = CompteRepository("JSON")
        compteRepository.deleteCompte(compte.getId(), object : Callback<Void?>() {
            @Override
            fun onResponse(call: Call<Void?>?, response: Response<Void?>) {
                if (response.isSuccessful()) {
                    showToast("Compte supprimé")
                    loadData("JSON")
                }
            }

            @Override
            fun onFailure(call: Call<Void?>?, t: Throwable?) {
                showToast("Erreur lors de la suppression")
            }
        })
    }

    private fun showToast(message: String) {
        runOnUiThread({ Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show() })
    }
}